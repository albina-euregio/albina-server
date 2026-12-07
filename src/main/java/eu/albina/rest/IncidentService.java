// SPDX-License-Identifier: AGPL-3.0-or-later
package eu.albina.rest;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.collect.Range;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import io.micronaut.serde.ObjectMapper;
import io.micronaut.serde.annotation.Serdeable;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Consumes;
import io.micronaut.http.annotation.Part;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.multipart.CompletedFileUpload;
import io.micronaut.http.server.types.files.SystemFile;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;

import eu.albina.controller.CrudRepository;
import eu.albina.controller.RegionRepository;
import eu.albina.controller.UserRepository;
import eu.albina.exception.AlbinaException;
import eu.albina.model.Incident;
import eu.albina.model.IncidentAttachment;
import eu.albina.model.Incidents;
import eu.albina.model.Region;
import eu.albina.model.User;
import eu.albina.model.enumerations.Role;
import eu.albina.util.GlobalVariables;
import eu.albina.util.JsonUtil;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.http.exceptions.HttpStatusException;
import io.micronaut.data.annotation.Repository;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.Principal;
import java.time.Duration;
import java.time.Instant;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

@Controller("/incidents")
@Tag(name = "incidents")
@Transactional
public class IncidentService {

	private static final Logger logger = LoggerFactory.getLogger(IncidentService.class);

	@Repository
	public interface IncidentRepository extends CrudRepository<Incident, String> {
		List<Incident> findByRegionIdAndDateTimeBetween(String regionId, String startInstant, String endInstant);

		default List<Incident> publicIncidents(String regionId, Range<Instant> range) {
			return findByRegionIdAndDateTimeBetween(regionId, range.lowerEndpoint().toString(), range.upperEndpoint().toString())
				.stream()
				.filter(Incident::isPublished)
				.toList();
		}

		@NonNull
		default Incident findOrThrow(UUID id) {
			return findById(id.toString())
				.orElseThrow(() -> new HttpStatusException(HttpStatus.NOT_FOUND, "No incident with id: " + id));
		}
	}

	@Inject
	IncidentRepository incidentRepository;

	@Inject
	RegionRepository regionRepository;

	@Inject
	UserRepository userRepository;

	@Inject
	ObjectMapper objectMapper;

	@Inject
	GlobalVariables globalVariables;

	private final Cache<String, String> publicIncidentsCache = CacheBuilder.newBuilder()
		.expireAfterWrite(Duration.ofMinutes(5))
		.maximumSize(1000)
		.build();

	/** Serialize with the given {@link JsonUtil.Views} class so only the matching fields are emitted. */
	private String writeWithView(Class<?> view, Object value) {
		try {
			return objectMapper.cloneWithViewClass(view).writeValueAsString(value);
		} catch (IOException e) {
			throw new HttpStatusException(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
		}
	}

	@Get
	@Secured(SecurityRule.IS_ANONYMOUS)
	@Produces(MediaType.APPLICATION_JSON)
	@Operation(summary = "List incidents for a region (public report data when unauthenticated)")
	@ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = Incidents.IncidentSchema.class))))
	public String getIncidents(
		@QueryValue("region") String regionId,
		@Parameter(description = "Season year, expanded to yyyy-10-01 until (yyyy+1)-10-01")
		@QueryValue("seasonYear") int seasonYear,
		@Parameter(description = DateControllerUtil.DATE_FORMAT_DESCRIPTION)
		@Nullable @QueryValue("startDate") String startDate,
		@Parameter(description = DateControllerUtil.DATE_FORMAT_DESCRIPTION)
		@Nullable @QueryValue("endDate") String endDate,
		@Nullable Authentication authentication
	) throws ExecutionException {
		if (canViewInternalData(authentication)) {
			Range<Instant> range = DateControllerUtil.parseHydrologicalYearInstantRange(Year.of(seasonYear));
			String startInstant = startDate != null ? DateControllerUtil.parseDate(startDate).toString() : range.lowerEndpoint().toString();
			String endInstant = endDate != null ? DateControllerUtil.parseDate(endDate).toString() : range.upperEndpoint().toString();
			List<Incident> incidents = incidentRepository.findByRegionIdAndDateTimeBetween(regionId, startInstant, endInstant);
			return writeWithView(JsonUtil.Views.Internal.class, incidents);
		}
		return publicIncidentsCache.get(regionId + "-" + seasonYear, () -> {
			Range<Instant> range = DateControllerUtil.parseHydrologicalYearInstantRange(Year.of(seasonYear));
			List<Incident> incidents = incidentRepository.publicIncidents(regionId, range);
			return writeWithView(JsonUtil.Views.Public.class, incidents);
		});
	}

	private static final Set<String> INTERNAL_ACCESS_ROLES = Set.of(Role.Str.ADMIN, Role.Str.FORECASTER, Role.Str.FOREMAN, Role.Str.OBSERVER);

	private static boolean canViewInternalData(@Nullable Authentication authentication) {
		if (authentication == null) return false;
		return !Collections.disjoint(INTERNAL_ACCESS_ROLES, authentication.getRoles());
	}

	/**
	 * Roles allowed to verify incidents and to change verified ones. Verifying an incident hands it over from a
	 * FOREMAN to the forecasters: the FOREMAN may then no longer edit, unpublish or delete it, only publish it.
	 */
	private static final Set<String> VERIFY_ROLES = Set.of(Role.Str.ADMIN, Role.Str.FORECASTER);

	private static boolean mayHandleVerified(Authentication authentication) {
		return !Collections.disjoint(VERIFY_ROLES, authentication.getRoles());
	}

	/** The {@code reportStatus} field of {@link Incidents.IncidentSchema}, all other fields are ignored. */
	@Serdeable
	@JsonIgnoreProperties(ignoreUnknown = true)
	record ReportStatusData(@Nullable String reportStatus) {
	}

	/** Whether the incident data has the verified status, which hands it over to the forecasters, failing closed. */
	private boolean isVerified(@Nullable Object data) {
		if (data == null) {
			return false;
		}
		try {
			ReportStatusData status = objectMapper.readValue(objectMapper.writeValueAsBytes(data), ReportStatusData.class);
			return status != null && isVerified(status.reportStatus());
		} catch (IOException e) {
			logger.warn("Failed to parse report status of incident data", e);
			return true;
		}
	}

	/** Throws 403 if the user may not handle verified incidents but sets the incident to verified. */
	private void checkReportStatus(Authentication authentication, @Nullable Object data) throws IOException {
		if (data == null || mayHandleVerified(authentication)) {
			return;
		}
		ReportStatusData status = objectMapper.readValue(objectMapper.writeValueAsBytes(data), ReportStatusData.class);
		if (status != null && isVerified(status.reportStatus())) {
			throw new HttpStatusException(HttpStatus.FORBIDDEN, "Only forecasters may verify an incident");
		}
	}

	static boolean isVerified(@Nullable String reportStatus) {
		return Incidents.ReportStatus.Verified.name().equals(reportStatus);
	}

	/** Throws 403 unless the user is assigned to the given region. */
	private void checkRegionPermission(Principal principal, String regionId) {
		User user;
		try {
			user = userRepository.findByIdOrElseThrow(principal);
		} catch (AlbinaException e) {
			throw new HttpStatusException(HttpStatus.FORBIDDEN, e.getMessage());
		}
		if (!user.hasPermissionForRegion(regionId)) {
			throw new HttpStatusException(HttpStatus.FORBIDDEN, "User is not authorized for region: " + regionId);
		}
	}

	/** Loads the incident for publishing, checking only that the user is assigned to its region: publishing is allowed in every status. */
	@NonNull
	private Incident findForPublish(UUID id, Authentication authentication) {
		Incident incident = incidentRepository.findOrThrow(id);
		checkRegionPermission(authentication, incident.getRegion().getId());
		return incident;
	}

	/**
	 * Loads the incident for a modifying request, checking that the user is assigned to its region and,
	 * unless allowed to handle verified incidents, that the incident is not verified.
	 */
	@NonNull
	private Incident findForWrite(UUID id, Authentication authentication) {
		Incident incident = findForPublish(id, authentication);
		if (!mayHandleVerified(authentication) && isVerified(incident.getData())) {
			throw new HttpStatusException(HttpStatus.FORBIDDEN, "Incident is verified and may only be changed by forecasters");
		}
		return incident;
	}

	@Get("/{id}")
	@Secured(SecurityRule.IS_ANONYMOUS)
	@Produces(MediaType.APPLICATION_JSON)
	@Operation(summary = "Get an incident by ID (public data when unauthenticated)")
	@ApiResponse(content = @Content(schema = @Schema(implementation = Incidents.IncidentSchema.class)))
	public String getIncident(@PathVariable UUID id, @Nullable Authentication authentication) {
		Incident incident = incidentRepository.findOrThrow(id);
		if (canViewInternalData(authentication)) {
			return writeWithView(JsonUtil.Views.Internal.class, incident);
		}
		if (!incident.isPublished()) {
			throw new HttpStatusException(HttpStatus.NOT_FOUND, "No incident with id: " + id);
		}
		return writeWithView(JsonUtil.Views.Public.class, incident);
	}

	@Post
	@Secured({Role.Str.ADMIN, Role.Str.FORECASTER, Role.Str.FOREMAN})
	@SecurityRequirement(name = AuthenticationService.SECURITY_SCHEME)
	@Operation(summary = "Create an incident")
	public HttpResponse<Incident> createIncident(
		@QueryValue("region") String regionId,
		@Body String body,
		Authentication authentication) {
		try {
			Object data = objectMapper.readValue(body, Object.class);
			checkReportStatus(authentication, data);
			Region region = regionRepository.findById(regionId)
				.orElseThrow(() -> new HttpStatusException(HttpStatus.NOT_FOUND, "No region with id: " + regionId));
			checkRegionPermission(authentication, region.getId());
			Incident incident = new Incident();
			incident.setRegion(region);
			incident.setData(data);
			return HttpResponse.created(incidentRepository.save(incident));
		} catch (IOException e) {
			logger.warn("Invalid JSON body for incident", e);
			throw new HttpStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
		}
	}

	@Put("/{id}")
	@Secured({Role.Str.ADMIN, Role.Str.FORECASTER, Role.Str.FOREMAN})
	@SecurityRequirement(name = AuthenticationService.SECURITY_SCHEME)
	@Operation(summary = "Update an incident")
	public Incident updateIncident(@PathVariable UUID id, @Body String body, Authentication authentication) {
		try {
			Object data = objectMapper.readValue(body, Object.class);
			Incident incident = findForWrite(id, authentication);
			checkReportStatus(authentication, data);
			incident.setData(data);
			return incidentRepository.update(incident);
		} catch (IOException e) {
			logger.warn("Invalid JSON body for incident", e);
			throw new HttpStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
		} finally {
			publicIncidentsCache.invalidateAll();
		}
	}

	@Post("/{id}/publish")
	@Secured({Role.Str.ADMIN, Role.Str.FORECASTER, Role.Str.FOREMAN})
	@SecurityRequirement(name = AuthenticationService.SECURITY_SCHEME)
	@Operation(summary = "Publish an incident")
	public Incident publishIncident(@PathVariable UUID id, @Body String body, Authentication authentication) {
		try {
			Object publicData = objectMapper.readValue(body, Object.class);
			if (publicData == null) {
				// otherwise the incident would be published without any public data
				throw new HttpStatusException(HttpStatus.BAD_REQUEST, "Missing public data");
			}
			Incident incident = findForPublish(id, authentication);
			incident.setPublishedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
			incident.setPublicData(publicData);
			return incidentRepository.update(incident);
		} catch (IOException e) {
			logger.warn("Invalid JSON body for incident", e);
			throw new HttpStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
		} finally {
			publicIncidentsCache.invalidateAll();
		}
	}

	@Delete("/{id}/publish")
	@Secured({Role.Str.ADMIN, Role.Str.FORECASTER, Role.Str.FOREMAN})
	@SecurityRequirement(name = AuthenticationService.SECURITY_SCHEME)
	@Operation(summary = "Unpublish an incident")
	public Incident unpublishIncident(@PathVariable UUID id, Authentication authentication) {
		try {
			Incident incident = findForWrite(id, authentication);
			incident.setPublishedAt(null);
			incident.setPublicData(null);
			return incidentRepository.update(incident);
		} finally {
			publicIncidentsCache.invalidateAll();
		}
	}

	@Delete("/{id}")
	@Secured({Role.Str.ADMIN, Role.Str.FORECASTER, Role.Str.FOREMAN})
	@SecurityRequirement(name = AuthenticationService.SECURITY_SCHEME)
	@Operation(summary = "Delete an incident")
	public HttpResponse<Void> deleteIncident(@PathVariable UUID id, Authentication authentication) {
		try {
			findForWrite(id, authentication);
			incidentRepository.deleteById(id.toString());
			return HttpResponse.noContent();
		} finally {
			publicIncidentsCache.invalidateAll();
		}
	}

	/** The {@code attachments} field of {@link Incidents.IncidentSchema}, all other fields are ignored. */
	@Serdeable
	@JsonIgnoreProperties(ignoreUnknown = true)
	record PublicAttachments(List<Incidents.Attachment> attachments) {
	}

	/**
	 * Whether the attachment is listed in the incident's public data and marked as public.
	 *
	 * @param resultOnParseError returned if the public data cannot be parsed, so callers can fail closed
	 */
	private boolean isPublicAttachment(Incident incident, UUID attachmentId, boolean resultOnParseError) {
		if (!incident.isPublished()) {
			return false;
		}
		try {
			PublicAttachments publicData = objectMapper.readValue(
				objectMapper.writeValueAsBytes(incident.getPublicData()), PublicAttachments.class);
			return publicData != null && publicData.attachments() != null
				&& publicData.attachments().stream()
					.anyMatch(a -> attachmentId.equals(a.id()) && Boolean.TRUE.equals(a.isPublic()));
		} catch (IOException e) {
			logger.warn("Failed to parse public data of incident {}", incident.getId(), e);
			return resultOnParseError;
		}
	}

	@Get("/{id}/attachment/{attachmentId}")
	@Secured(SecurityRule.IS_ANONYMOUS)
	@Operation(summary = "Get incident attachment (public data when unauthenticated)")
	@Produces(MediaType.APPLICATION_OCTET_STREAM)
	@ExecuteOn(TaskExecutors.IO)
	public SystemFile getIncidentAttachment(@PathVariable UUID id, @PathVariable UUID attachmentId,
			@Nullable Authentication authentication) {
		Incident incident = incidentRepository.findOrThrow(id);
		// do not distinguish between an unpublished incident and a non-public attachment
		if (!canViewInternalData(authentication) && !isPublicAttachment(incident, attachmentId, false)) {
			throw new HttpStatusException(HttpStatus.NOT_FOUND, "No incident with id: " + id);
		}
		Path attachment = getAttachmentPath(id, attachmentId);
		return new SystemFile(attachment.toFile(), MediaType.APPLICATION_OCTET_STREAM_TYPE);
	}

	@Delete("/{id}/attachment/{attachmentId}")
	@Secured({Role.Str.ADMIN, Role.Str.FORECASTER, Role.Str.FOREMAN})
	@SecurityRequirement(name = AuthenticationService.SECURITY_SCHEME)
	@Operation(summary = "Delete incident attachment")
	@ExecuteOn(TaskExecutors.IO)
	public HttpResponse<Void> deleteIncidentAttachment(@PathVariable UUID id, @PathVariable UUID attachmentId,
			Authentication authentication) {
		findForWrite(id, authentication);
		Path attachment = getAttachmentPath(id, attachmentId);
		try {
			Files.delete(attachment);
			logger.info("Deleted attachment {} for incident {}", attachmentId, id);
			return HttpResponse.noContent();
		} catch (IOException e) {
			logger.warn("Failed to delete incident attachment", e);
			throw new HttpStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
		}
	}

	@Post("/{id}/attachment")
	@Secured({Role.Str.ADMIN, Role.Str.FORECASTER, Role.Str.FOREMAN})
	@SecurityRequirement(name = AuthenticationService.SECURITY_SCHEME)
	@Operation(summary = "Upload incident attachment")
	@Consumes(MediaType.MULTIPART_FORM_DATA)
	@ExecuteOn(TaskExecutors.IO)
	public IncidentAttachment uploadIncidentAttachment(
		@PathVariable UUID id,
		@Part("file") CompletedFileUpload file,
		Authentication authentication) {
		findForWrite(id, authentication);
		UUID uuid = UUID.randomUUID();
		try {
			Path attachment = getAttachmentPath(id, uuid);
			Files.createDirectories(attachment.getParent());
			Files.copy(file.getInputStream(), attachment, StandardCopyOption.REPLACE_EXISTING);
			logger.info("Uploaded attachment {} for incident {} to {} ({} bytes)",
				file.getFilename(), id, attachment, Files.size(attachment));
			String mediaType = file.getContentType().map(MediaType::getName).orElse(null);
			return new IncidentAttachment(uuid, Instant.now(), file.getFilename(), mediaType);
		} catch (IOException e) {
			logger.warn("Failed to save incident attachment", e);
			throw new HttpStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
		}
	}

	private Path getAttachmentPath(UUID id, UUID attachmentId) {
		return Path.of(globalVariables.getIncidentsPath()).resolve(id.toString()).resolve(attachmentId.toString());
	}

}
