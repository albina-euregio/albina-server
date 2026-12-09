// SPDX-License-Identifier: AGPL-3.0-or-later
package eu.albina.caaml;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import eu.albina.AvalancheBulletinTestUtils;
import eu.albina.RegionTestUtils;
import eu.albina.controller.RegionRepository;
import eu.albina.jobs.PublicationStrategy;
import eu.albina.model.LocalServerInstance;
import eu.albina.model.Region;
import eu.albina.util.JsonUtil;
import io.micronaut.serde.ObjectMapper;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import net.javacrumbs.jsonunit.JsonAssert;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import com.google.common.io.Resources;

import eu.albina.controller.AvalancheReportController;
import eu.albina.model.AvalancheBulletin;
import eu.albina.model.AvalancheReport;
import eu.albina.model.enumerations.LanguageCode;
import org.caaml.v6.DangerRatingValue;

@MicronautTest
public class CaamlTest {

	private LocalServerInstance serverInstance;
	private Region regionEuregio;

	@Inject
	AvalancheBulletinTestUtils avalancheBulletinTestUtils;

	@Inject
	RegionTestUtils regionTestUtils;

	@Inject
	Caaml caaml;

	@Inject
	ObjectMapper objectMapper;

	@Inject
	private RegionRepository regionRepository;

	@BeforeEach
	public void setUp() throws Exception {
		serverInstance = new LocalServerInstance(false, false, "/foo/bar/baz/bulletins/", null, null,"/foo/bar/baz/simple/", null);
		regionEuregio = regionTestUtils.regionEuregio();
	}

	@Disabled
	@Test
	public void createOldCaamlFiles() throws Exception {
		for (LocalDate date = LocalDate.parse("2018-12-04"); date
				.isBefore(LocalDate.parse("2019-05-07")); date = date.plusDays(1)) {
			createOldCaamlFiles(date);
		}
		for (LocalDate date = LocalDate.parse("2019-11-16"); date
				.isBefore(LocalDate.parse("2020-05-04")); date = date.plusDays(1)) {
			createOldCaamlFiles(date);
		}
	}

	@Disabled
	@Test
	public void createOldCaamlFiles2022() throws Exception {
		for (LocalDate date = LocalDate.parse("2020-11-01");
			 date.isBefore(LocalDate.parse("2022-05-02"));
			 date = date.plusDays(1)) {
			try {
				createOldCaamlFiles(date);
			} catch (FileNotFoundException e) {
				LoggerFactory.getLogger(getClass()).warn("Not found {}", e.getMessage());
			}
		}
	}

	private void createOldCaamlFiles(LocalDate date) throws Exception {
		LoggerFactory.getLogger(getClass()).info("Loading {}", date);
		AvalancheReport avalancheReport = date.isAfter(LocalDate.parse("2020-10-01")) ? loadFromURL(date): loadFromDatabase(date);
		for (LanguageCode language : avalancheReport.getRegion().getEnabledLanguages()) {
			Path path = Paths.get(String.format("/tmp/bulletins/%s/%s_%s%s", date, date, language, "_CAAMLv6.json"));
			String caaml = this.caaml.createCaaml(avalancheReport, List.of(), language, CaamlVersion.V6_JSON);
			LoggerFactory.getLogger(getClass()).info("Writing {}", path);
			Files.createDirectories(path.getParent());
			Files.writeString(path, caaml, StandardCharsets.UTF_8);
		}
	}

	private AvalancheReport loadFromURL(LocalDate date) throws Exception {
		URL url = URI.create(String.format("https://static.avalanche.report/bulletins/%s/avalanche_report.json", date)).toURL();
		LoggerFactory.getLogger(getClass()).info("Fetching bulletins from {}", url);
		List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(url);
		return AvalancheReport.of(bulletins, regionEuregio, serverInstance);
	}

	private AvalancheReport loadFromDatabase(LocalDate date) throws Exception {
		Instant instant = date.atStartOfDay(PublicationStrategy.localZone()).withZoneSameInstant(ZoneOffset.UTC).toInstant();
		List<AvalancheBulletin> bulletins = new AvalancheReportController().getPublishedBulletins(instant, regionRepository.getPublishBulletinRegions());
		AvalancheReport report = AvalancheReport.of(bulletins, regionEuregio, serverInstance);
		Path path = Paths.get(String.format("/tmp/bulletins/%s/avalanche_report.json", date));
		Files.createDirectories(path.getParent());
		String json = objectMapper.cloneWithViewClass(JsonUtil.Views.Public.class).writeValueAsString(bulletins);
		Files.writeString(path, json, StandardCharsets.UTF_8);
		return report;
	}

	private void toCAAMLv6(String bulletinResource, String expectedCaamlResource, String... previousBulletinResource) throws Exception {
		final AvalancheReport avalancheReport = getAvalancheReport(bulletinResource);
		List<AvalancheReport> previousReports = Arrays.stream(previousBulletinResource).map(this::getAvalancheReport).toList();

		toCAAMLv6(avalancheReport, previousReports, expectedCaamlResource, CaamlVersion.V6_JSON);
		toCAAMLv6(avalancheReport, previousReports, expectedCaamlResource.replaceFirst(".json$", ".xml"), CaamlVersion.V6);
	}

	private AvalancheReport getAvalancheReport(String bulletinResource) {
		try {
			final URL resource = Resources.getResource(bulletinResource);
			final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
			return AvalancheReport.of(bulletins, null, null);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private void toCAAMLv6(AvalancheReport avalancheReport, List<AvalancheReport> previousReports, String expectedCaamlResource, CaamlVersion version) throws IOException, SAXException {
		String caaml = this.caaml.createCaaml(avalancheReport, previousReports, LanguageCode.en, version);
		// Files.write(Paths.get("src/test/resources/" + expectedCaamlResource), caaml.getBytes(StandardCharsets.UTF_8));
        String expected = Resources.toString(Resources.getResource(expectedCaamlResource), StandardCharsets.UTF_8);
		if (version == CaamlVersion.V6_JSON) {
			JsonAssert.assertJsonEquals(expected, caaml);
		} else {
			Assertions.assertEquals(expected, caaml);
		}
		CaamlValidator.validateCaamlBulletin(caaml, version);
	}

	@Test
	public void toCAAMLv6_a() throws Exception {
		toCAAMLv6("2019-01-16.json", "2019-01-16.caaml.v6.json");
	}

	@Test
	public void toCAAMLv6_b() throws Exception {
		toCAAMLv6("2019-01-17.json", "2019-01-17.caaml.v6.json");
	}

	@Test
	public void toCAAMLv6_c() {
		Assertions.assertThrowsExactly(SAXParseException.class, () -> toCAAMLv6("2022-11-10.dev.json", "2022-11-10.dev.caaml.v6.json"));
	}

	@Test
	public void toCAAMLv6_d() throws Exception {
		toCAAMLv6("2018-12-27.json", "2018-12-27.caaml.v6.json");
	}

	@Test
	public void toCAAMLv6_e() throws Exception {
		toCAAMLv6("2022-12-20.json", "2022-12-20.caaml.v6.json");
	}

	@Test
	public void toCAAMLv6_f() throws Exception {
		toCAAMLv6("2023-12-01.json", "2023-12-01.caaml.v6.json");
	}

	@Test
	public void toCAAMLv6_g() throws Exception {
		toCAAMLv6("2023-12-21.json", "2023-12-21.caaml.v6.json");
	}


	@Test
	public void toCAAMLv6_h() throws Exception {
		toCAAMLv6("2026-04-13.json", "2026-04-13.caaml.v6.json", "2026-04-10.json", "2026-04-11.json", "2026-04-12.json");
	}

	@Test
	public void toCAAMLv6_subdivision() throws Exception {
		AvalancheReport avalancheReport = getAvalancheReport("2026-04-12.json");
		Set<CaamlCustomData> customData = EnumSet.of(CaamlCustomData.SLF_SUBDIVISION);
		String json = caaml.createCaaml(avalancheReport, List.of(), LanguageCode.en, CaamlVersion.V6_JSON, customData);
		Assertions.assertTrue(json.matches("(?s).*\\{\"CH\":\\{\"subdivision\":\"(minus|neutral|plus)\"}}.*"), json);
		CaamlValidator.validateCaamlBulletin(json, CaamlVersion.V6_JSON);
		String xml = caaml.createCaaml(avalancheReport, List.of(), LanguageCode.en, CaamlVersion.V6, customData);
		Assertions.assertTrue(xml.contains("<subdivision>"), xml);
		CaamlValidator.validateCaamlBulletin(xml, CaamlVersion.V6);
		Assertions.assertFalse(caaml.createCaaml(avalancheReport, List.of(), LanguageCode.en, CaamlVersion.V6_JSON).contains("subdivision"));
	}

	@Test
	public void toCAAMLv6_ES_AR() throws Exception {
		toCAAMLv6("aludes.aragon.es/2025-09-17.json", "aludes.aragon.es/2025-09-17.caaml.v6.json");
	}

	@Test
	public void toCAAMLv6_custom_data_images() throws Exception {
		toCAAMLv6("bulletin_with_photos.json", "bulletin_with_photos.caaml.v6.json");
	}

	/**
	 * Cross-border bulletin 2fa71a64 (AT-07 and IT-32-BZ) in the AT-07 CAAML: the previous AT-07 reports only
	 * contain AT-07 micro regions as published regions, hence the previous IT-32-BZ reports are needed as well.
	 */
	@Test
	public void toCAAMLv6_tendencyProgressionCrossBorder() {
		Region tyrol = regionTestUtils.regionTyrol();
		Region southTyrol = regionTestUtils.regionSouthTyrol();
		AvalancheReport report = AvalancheReport.of(getAvalancheReport("2026-04-13.json").getBulletins().stream()
			.filter(b -> b.getPublishedRegions().stream().anyMatch(tyrol::affects))
			.toList(), tyrol, serverInstance);
		Map<String, List<DangerRatingValue>> expected = Map.of(
			"AT-07-19", List.of(DangerRatingValue.considerable, DangerRatingValue.considerable, DangerRatingValue.considerable),
			"IT-32-BZ-05-03", List.of(DangerRatingValue.considerable, DangerRatingValue.considerable, DangerRatingValue.considerable));

		List<AvalancheReport> previousReports = Stream.of("2026-04-10.json", "2026-04-11.json", "2026-04-12.json")
			.map(resource -> getAvalancheReport(resource).getBulletins())
			.map(bulletins -> Stream.of(tyrol, southTyrol)
				.flatMap(region -> bulletins.stream()
					.filter(b -> b.getPublishedRegions().stream().anyMatch(region::affects))
					.map(b -> b.withRegionFilter(region)))
				.toList())
			.map(bulletins -> AvalancheReport.of(bulletins, tyrol, serverInstance))
			.toList();
		Map<String, List<DangerRatingValue>> actual = getTendencyProgression(report, previousReports);
		Assertions.assertEquals(List.of("2026-04-10", "2026-04-11", "2026-04-12"), getTendencyProgressionDates(report, previousReports));
		expected.forEach((microRegion, ratings) -> Assertions.assertEquals(ratings, actual.get(microRegion), microRegion));

		// previous AT-07 reports only: no tendency progression for IT-32-BZ micro regions
		List<AvalancheReport> previousTyrolReports = previousReports.stream()
			.map(r -> AvalancheReport.of(r.getBulletins().stream()
				.filter(b -> b.getPublishedRegions().stream().anyMatch(tyrol::affects))
				.filter(b -> b.getPublishedRegions().stream().noneMatch(southTyrol::affects))
				.toList(), tyrol, serverInstance))
			.toList();
		Map<String, List<DangerRatingValue>> actualTyrol = getTendencyProgression(report, previousTyrolReports);
		Assertions.assertEquals(expected.get("AT-07-19"), actualTyrol.get("AT-07-19"));
		Assertions.assertEquals(Arrays.asList(null, null, null), actualTyrol.get("IT-32-BZ-05-03"));
	}

	private Map<String, List<DangerRatingValue>> getTendencyProgression(AvalancheReport report, List<AvalancheReport> previousReports) {
		return getBulletin2fa71a64(report, previousReports).getCustomData().ALBINA().tendencyProgression().dangerRatings();
	}

	private List<String> getTendencyProgressionDates(AvalancheReport report, List<AvalancheReport> previousReports) {
		return getBulletin2fa71a64(report, previousReports).getCustomData().ALBINA().tendencyProgression().dates().stream()
			.map(LocalDate::toString)
			.toList();
	}

	private org.caaml.v6.AvalancheBulletin getBulletin2fa71a64(AvalancheReport report, List<AvalancheReport> previousReports) {
		return new Caaml6(report, previousReports, LanguageCode.en).toCAAML().getBulletins().stream()
			.filter(b -> b.getBulletinID().startsWith("2fa71a64"))
			.findFirst()
			.orElseThrow();
	}
}
