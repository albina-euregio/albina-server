// SPDX-License-Identifier: AGPL-3.0-or-later
package eu.albina.util;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.google.common.io.Resources;
import eu.albina.caaml.Caaml6;
import eu.albina.map.MapImageFormat;
import eu.albina.map.MapUtil;
import eu.albina.model.AvalancheReport;
import eu.albina.model.EawsMatrixInformation;
import eu.albina.model.Region;
import eu.albina.model.enumerations.Aspect;
import eu.albina.model.enumerations.BulletinStatus;
import eu.albina.model.enumerations.DangerPattern;
import eu.albina.model.enumerations.DaytimeDependency;
import eu.albina.model.enumerations.LanguageCode;
import eu.albina.model.enumerations.Tendency;
import org.caaml.v6.AvalancheBulletin;
import org.caaml.v6.AvalancheBulletins;
import org.caaml.v6.AvalancheBulletinsCustomData;
import org.caaml.v6.AvalancheProblem;
import org.caaml.v6.AvalancheProblemType;
import org.caaml.v6.DangerRatingValue;
import org.caaml.v6.TendencyType;
import org.caaml.v6.Texts;
import org.caaml.v6.ValidTimePeriod;

public record EmailUtil(AvalancheReport avalancheReport, AvalancheBulletins bulletins, LanguageCode lang) {

	/** Opens a layout table. Outlook needs the presentational attributes on every one of them. */
	private static final String TABLE = "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\"";

	/** Separates one avalanche problem from the next. Outlook supports padding on cells, not on tables. */
	private static final String PROBLEM_CELL = "padding: 10px;";

	/** Separates the daytime row from the avalanche problems below it. */
	private static final String ROW_BORDER = "border-bottom: 1px solid #e6eef2; padding-bottom: 5px;";

	/** A cell of the danger scale legend. Outlook renders a coloured cell, but not an empty table. */
	private static final String SWATCH = "<td width=\"75\" height=\"10\" style=\"font-size: 0; line-height: 0;\"";

	/** Keeps Outlook from scaling the whole mail up on displays with more than 96 dpi. */
	private static final String MSO_PIXELS_PER_INCH = "<!--[if mso]><xml><o:OfficeDocumentSettings>"
		+ "<o:PixelsPerInch>96</o:PixelsPerInch></o:OfficeDocumentSettings></xml><![endif]-->";

	public EmailUtil(AvalancheReport avalancheReport, LanguageCode lang) {
		this(avalancheReport, new Caaml6(avalancheReport, List.of(), lang).toCAAML(), lang);
	}

	public static String createBulletinEmailHtml(AvalancheReport avalancheReport, LanguageCode lang) {
		return new EmailUtil(avalancheReport, lang).createBulletinEmailHtml();
	}

	static String getDangerPatternLink(LanguageCode lang, Region region, DangerPattern dangerPattern) {
		return String.format("%s/education/danger-patterns#%s",
			region.getWebsiteUrl(lang), DangerPattern.getCAAMLv6String(dangerPattern));
	}

	static String getAvalancheProblemLink(LanguageCode lang, Region region, AvalancheProblemType problemType) {
		return String.format("%s/education/avalanche-problems#%s", region.getWebsiteUrl(lang), problemType.name());
	}

	String createBulletinEmailHtml() {
		Region region = avalancheReport.getRegion();
		String serverImagesUrl = region.getServerImagesUrl();
		String color = region.getEmailColor();
		String ci = serverImagesUrl + region.getImageColorbarColorPath();
		String website = region.getWebsiteUrlWithDate(lang, avalancheReport);
		String mapsUrl = avalancheReport.getMapsUrl();
		boolean daytime = bulletins.getBulletins().stream().anyMatch(AvalancheBulletin::hasDaytimeDependency);

		String publicationDate = avalancheReport.getPublicationDate(lang);
		String publishedAt = publicationDate.isEmpty() ? "" : lang.getBundleString("published");
		String headline = avalancheReport.getStatus() == BulletinStatus.republished
			? lang.getBundleString("headline.update")
			: lang.getCaamlBundleString("forecast.label");
		String textAm = daytime ? lang.getCaamlBundleString("validTimePeriod.earlier") : "";
		String textPm = daytime ? lang.getCaamlBundleString("validTimePeriod.later") : "";
		String overview = daytime
			? mapsUrl + "/" + MapUtil.getOverviewMapFilename(region, DaytimeDependency.am, false)
			: mapsUrl + "/" + MapUtil.getOverviewMapFilename(region, DaytimeDependency.fd, false);
		String overviewPM = daytime
			? mapsUrl + "/" + MapUtil.getOverviewMapFilename(region, DaytimeDependency.pm, false)
			: null;

		StringWriter out = new StringWriter();
		PrintWriter pw = new PrintWriter(out);

		// head
		pw.print("<!DOCTYPE html>");
		pw.format("<html lang=\"%s\" xmlns:o=\"urn:schemas-microsoft-com:office:office\">", lang);
		pw.print("<head>");
		pw.print("<meta charset=\"utf-8\"/>");
		pw.print("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"/>");
		pw.print("<meta name=\"x-apple-disable-message-reformatting\"/>");
		pw.format("<title>%s</title>", lang.getCaamlBundleString("forecast.label"));
		pw.print(MSO_PIXELS_PER_INCH);
		pw.format("<style>%s</style>", css("templates/EmailUtil.css").replace("var(--albina-color)", "#" + color));
		pw.print("</head>");
		pw.print("<body bgcolor=\"#FFFFFF\" style=\"margin: 0; padding: 0;\">");

		// header
		pw.print(TABLE + " class=\"head-wrap\" bgcolor=\"#FFFFFF\">");
		pw.print("<tr>");
		pw.print("<td>");
		pw.print("<img height=\"4\" style=\"width: 100%;\" src=\"" + ci + "\" alt=\"\"/>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("<tr>");
		pw.print("<td class=\"header container\" style=\"padding: 15px;\">");
		pw.print("<div class=\"content\">");
		pw.print(TABLE + ">");
		pw.print("<tr>");
		pw.print("<td>");
		pw.format("<p class=\"lead\">%s</p>", headline);
		pw.format("<h2>%s</h2>", avalancheReport.getDate(lang));
		pw.format("<p class=\"small\">%s<b>%s</b>", publishedAt, publicationDate);
		pw.print("</p>");
		pw.print("</td>");
		pw.print("<td align=\"right\">");
		pw.format("<a href=\"%s\">", website);
		pw.format("<img width=\"110\" src=\"%s\" alt=\"%s\"/>", serverImagesUrl + region.getLogoPath(),
			region.getWebsiteName(lang));
		pw.print("</a>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");
		pw.print("</div>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");

		// overview maps
		pw.print(TABLE + " align=\"center\" class=\"body-wrap\" bgcolor=\"#FFFFFF\">");
		pw.print("<tr>");
		pw.print("<td class=\"container\" style=\"padding: 15px 0;\" bgcolor=\"#FFFFFF\">");
		pw.print("<div class=\"content\">");
		pw.print(TABLE + ">");
		if (daytime) {
			pw.print("<tr>");
			pw.print("<td>");
			pw.format("<h2 class=\"map-daytime-text\">%s</h2>", textAm);
			pw.print("</td>");
			pw.print("</tr>");
		}
		appendOverviewMap(pw, website, overview);
		if (daytime) {
			pw.print("<tr>");
			pw.print("<td style=\"padding-top: 15px;\">");
			pw.format("<h2 class=\"map-daytime-text\">%s</h2>", textPm);
			pw.print("</td>");
			pw.print("</tr>");
			appendOverviewMap(pw, website, overviewPM);
		}
		pw.print("</table>");
		pw.print("</div>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");

		// danger scale
		pw.print(TABLE + " align=\"center\" style=\"width: auto; margin-left: auto; margin-right: auto; text-align: center;\">");
		pw.print("<tr>");
		pw.print(SWATCH + " bgcolor=\"#CCFF66\">&nbsp;</td>");
		pw.print(SWATCH + " bgcolor=\"#FFFF00\">&nbsp;</td>");
		pw.print(SWATCH + " bgcolor=\"#FF9900\">&nbsp;</td>");
		pw.print(SWATCH + " bgcolor=\"#FF0000\">&nbsp;</td>");
		pw.format(SWATCH + " bgcolor=\"#FF0000\" background=\"%sbg_checkered.png\">&nbsp;</td>", serverImagesUrl);
		pw.print("</tr>");
		pw.print("<tr>");
		pw.print("<td>");
		pw.print("<p class=\"danger-rating\">");
		pw.print("<b>1</b>");
		pw.print("</p>");
		pw.print("</td>");
		pw.print("<td>");
		pw.print("<p class=\"danger-rating\">");
		pw.print("<b>2</b>");
		pw.print("</p>");
		pw.print("</td>");
		pw.print("<td>");
		pw.print("<p class=\"danger-rating\">");
		pw.print("<b>3</b>");
		pw.print("</p>");
		pw.print("</td>");
		pw.print("<td>");
		pw.print("<p class=\"danger-rating\">");
		pw.print("<b>4</b>");
		pw.print("</p>");
		pw.print("</td>");
		pw.print("<td>");
		pw.print("<p class=\"danger-rating\">");
		pw.print("<b>5</b>");
		pw.print("</p>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("<tr>");
		pw.print("<td>");
		pw.format("<p class=\"danger-rating\">%s</p>", lang.getCaamlBundleString("dangerRating.low"));
		pw.print("</td>");
		pw.print("<td>");
		pw.format("<p class=\"danger-rating\">%s</p>", lang.getCaamlBundleString("dangerRating.moderate"));
		pw.print("</td>");
		pw.print("<td>");
		pw.format("<p class=\"danger-rating\">%s</p>", lang.getCaamlBundleString("dangerRating.considerable"));
		pw.print("</td>");
		pw.print("<td>");
		pw.format("<p class=\"danger-rating\">%s</p>", lang.getCaamlBundleString("dangerRating.high"));
		pw.print("</td>");
		pw.print("<td>");
		pw.format("<p class=\"danger-rating\">%s</p>", lang.getCaamlBundleString("dangerRating.very_high"));
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");

		// general headline
		getGeneralHeadline().ifPresent(generalHeadline -> {
			pw.print(TABLE + " class=\"body-wrap\" bgcolor=\"#FFFFFF\">");
			pw.print("<tr>");
			pw.print("<td class=\"container\" style=\"padding: 15px 0;\" bgcolor=\"#FFFFFF\">");
			pw.print("<div class=\"content\">");
			pw.format("<h2>%s</h2>", generalHeadline);
			pw.print("</div>");
			pw.print("</td>");
			pw.print("</tr>");
			pw.print("</table>");
		});

		for (AvalancheBulletin bulletin : bulletins.getBulletins()) {
			appendBulletin(pw, bulletin, color);
		}

		// footer
		appendFooter(pw, region, lang);
		pw.print("<img height=\"4\" style=\"width: 100%;\" src=\"" + ci + "\" alt=\"\"/>");
		pw.print("</body>");
		pw.print("</html>");

		pw.flush();
		return out.toString();
	}

	/**
	 * Creates the footer with the imprint and the unsubscribe link, as used in all email newsletters.
	 */
	public static String createFooterHtml(Region region, LanguageCode lang) {
		StringWriter out = new StringWriter();
		PrintWriter pw = new PrintWriter(out);
		appendFooter(pw, region, lang);
		pw.flush();
		return out.toString();
	}

	/** The widest an image in a mail gets, matching the map of the bulletin mail. */
	static final int MAX_IMAGE_WIDTH = 600;

	/** The width of an image in a gallery, which is laid out with {@value #GALLERY_COLUMNS} images per row. */
	static final int GALLERY_IMAGE_WIDTH = 290;

	private static final int GALLERY_COLUMNS = 2;

	private static final String RESPONSIVE_IMAGE_STYLE = "max-width:100%;height:auto;";

	private static final Pattern IMG_TAG = Pattern.compile("<img\\b[^>]*>", Pattern.CASE_INSENSITIVE);
	private static final Pattern IMG_WIDTH = Pattern.compile("\\swidth\\s*=\\s*[\"']?(\\d+)[\"']?", Pattern.CASE_INSENSITIVE);
	private static final Pattern IMG_DROPPED = Pattern.compile("\\s(?:height|sizes|srcset)\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern STYLE = Pattern.compile("\\sstyle\\s*=\\s*(\"[^\"]*\"|'[^']*')", Pattern.CASE_INSENSITIVE);
	private static final Pattern WRAPPER_WIDTH = Pattern.compile("(<(?:div|figure)\\b[^>]*\\sstyle\\s*=\\s*[\"'][^\"']*?)(?<![-\\w])width\\s*:\\s*(\\d+)px", Pattern.CASE_INSENSITIVE);
	private static final Pattern GALLERY_START = Pattern.compile("<figure\\b[^>]*\\sclass\\s*=\\s*[\"'][^\"']*\\bwp-block-gallery\\b[^>]*>", Pattern.CASE_INSENSITIVE);
	private static final Pattern FIGURE_TAG = Pattern.compile("<(/?)figure\\b[^>]*>", Pattern.CASE_INSENSITIVE);
	private static final Pattern FIGCAPTION = Pattern.compile("<figcaption\\b[^>]*>(.*?)</figcaption>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

	/**
	 * Makes the images of external HTML, such as a WordPress blog post, fit the width of the mail client.
	 * Mail clients ignore {@code srcset} and stylesheets, so each image gets an inline {@code max-width},
	 * and a {@code width} attribute of at most {@value #MAX_IMAGE_WIDTH} for Outlook, which ignores {@code max-width}.
	 * WordPress galleries, laid out by the stylesheet of the blog, become tables with {@value #GALLERY_COLUMNS} images per row.
	 */
	public static String makeImagesResponsive(String html) {
		if (html == null || html.isEmpty()) {
			return html;
		}
		html = galleriesToTables(html);
		html = WRAPPER_WIDTH.matcher(html).replaceAll("$1max-width:$2px;width:100%");
		return IMG_TAG.matcher(html).replaceAll(match -> Matcher.quoteReplacement(makeImageResponsive(match.group(), MAX_IMAGE_WIDTH)));
	}

	/**
	 * Replaces each {@code <figure class="wp-block-gallery">} with a table, as mail clients cannot lay out the nested
	 * {@code <figure>} of each image side by side. A gallery that is not closed is left as it is.
	 */
	private static String galleriesToTables(String html) {
		StringBuilder result = new StringBuilder();
		Matcher gallery = GALLERY_START.matcher(html);
		int position = 0;
		while (gallery.find(position)) {
			List<String> items = new ArrayList<>();
			StringBuilder outsideItems = new StringBuilder();
			Matcher figure = FIGURE_TAG.matcher(html);
			figure.region(gallery.end(), html.length());
			int depth = 1;
			int segmentStart = gallery.end();
			int end = -1;
			while (figure.find()) {
				boolean closing = !figure.group(1).isEmpty();
				if (!closing) {
					if (depth == 1) {
						outsideItems.append(html, segmentStart, figure.start());
						segmentStart = figure.end();
					}
					depth++;
				} else if (--depth == 1) {
					items.add(html.substring(segmentStart, figure.start()));
					segmentStart = figure.end();
				} else if (depth == 0) {
					outsideItems.append(html, segmentStart, figure.start());
					end = figure.end();
					break;
				}
			}
			if (end < 0) {
				break;
			}
			result.append(html, position, gallery.start());
			result.append(galleryTable(items, outsideItems.toString()));
			position = end;
		}
		return result.append(html, position, html.length()).toString();
	}

	private static String galleryTable(List<String> items, String outsideItems) {
		StringBuilder table = new StringBuilder(TABLE + " width=\"100%\" style=\"width: 100%; margin-bottom: 10px;\">");
		for (int i = 0; i < items.size(); i += GALLERY_COLUMNS) {
			table.append("<tr>");
			for (int column = 0; column < GALLERY_COLUMNS; column++) {
				table.append("<td width=\"50%\" valign=\"top\" style=\"width: 50%; padding: 5px; vertical-align: top;\">");
				if (i + column < items.size()) {
					String item = IMG_TAG.matcher(items.get(i + column)).replaceAll(match ->
						Matcher.quoteReplacement(makeImageResponsive(match.group(), GALLERY_IMAGE_WIDTH)));
					table.append(FIGCAPTION.matcher(item).replaceAll("<p class=\"small\" style=\"font-size: 12px; margin: 5px 0 0;\">$1</p>"));
				} else {
					table.append("&nbsp;");
				}
				table.append("</td>");
			}
			table.append("</tr>");
		}
		Matcher caption = FIGCAPTION.matcher(outsideItems);
		if (caption.find()) {
			table.append("<tr><td colspan=\"").append(GALLERY_COLUMNS).append("\" style=\"padding: 5px;\">")
				.append("<p class=\"small\" style=\"font-size: 12px; margin: 0;\">").append(caption.group(1)).append("</p>")
				.append("</td></tr>");
		}
		return table.append("</table>").toString();
	}

	private static String makeImageResponsive(String img, int maxWidth) {
		boolean selfClosing = img.endsWith("/>");
		String tag = img.substring(0, img.length() - (selfClosing ? 2 : 1));
		tag = IMG_DROPPED.matcher(tag).replaceAll("").stripTrailing();

		Matcher width = IMG_WIDTH.matcher(tag);
		int naturalWidth = width.find() ? Integer.parseInt(width.group(1)) : maxWidth;
		tag = width.replaceAll("");
		tag += " width=\"" + Math.min(naturalWidth, maxWidth) + "\"";

		Matcher style = STYLE.matcher(tag);
		if (style.find()) {
			String value = style.group(1);
			String css = value.substring(1, value.length() - 1).strip();
			if (!css.contains(RESPONSIVE_IMAGE_STYLE)) {
				if (!css.isEmpty() && !css.endsWith(";")) {
					css += ";";
				}
				css += RESPONSIVE_IMAGE_STYLE;
			}
			tag = style.replaceFirst(Matcher.quoteReplacement(" style=\"" + css.replace("\"", "'") + "\""));
		} else {
			tag += " style=\"" + RESPONSIVE_IMAGE_STYLE + "\"";
		}
		return tag + (selfClosing ? " />" : ">");
	}

	private static void appendFooter(PrintWriter pw, Region region, LanguageCode lang) {
		pw.print(TABLE + " class=\"footer-wrap\" bgcolor=\"#FFFFFF\">");
		pw.print("<tr>");
		pw.print("<td class=\"container\" style=\"padding: 15px 0;\">");
		pw.print("<div class=\"content\">");
		pw.print(TABLE + ">");
		pw.print("<tr>");
		pw.print("<td align=\"center\">");
		pw.print("<p>");
		pw.format("<a href=\"%s\">%s</a>", region.getImprintLink(lang), lang.getBundleString("email.imprint"));
		pw.print("</p>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");
		pw.print("</div>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("<tr>");
		pw.print("<td class=\"container\" style=\"padding: 15px 0;\">");
		pw.print("<div class=\"content\">");
		pw.print(TABLE + ">");
		pw.print("<tr>");
		pw.print("<td align=\"center\">");
		pw.print("<p>");
		pw.print("<a href=\"{%link_unsubscribe}\">" + lang.getBundleString("email.unsubscribe") + "</a>");
		pw.print("</p>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");
		pw.print("</div>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");
	}

	private Optional<String> getGeneralHeadline() {
		return Optional.ofNullable(bulletins.getCustomData())
			.map(AvalancheBulletinsCustomData::ALBINA)
			.map(AvalancheBulletinsCustomData.ALBINA::generalHeadline);
	}

	private void appendOverviewMap(PrintWriter pw, String website, String map) {
		pw.print("<tr>");
		pw.print("<td>");
		pw.print("<p class=\"last\" style=\"text-align: center;\">");
		pw.format("<a href=\"%s\">", website);
		pw.format("<img width=\"600\" style=\"max-width: 600px;\" src=\"%s\" alt=\"%s\"/>", map,
			lang.getCaamlBundleString("forecast.label"));
		pw.print("</a>");
		pw.print("</p>");
		pw.print("</td>");
		pw.print("</tr>");
	}

	static String css(String resourceName) {
		try {
			URL resource = Resources.getResource(resourceName);
			return Resources.readLines(resource, StandardCharsets.UTF_8).stream()
				.map(String::trim)
				.filter(l -> !l.isEmpty())
				.filter(l -> !(l.startsWith("/*") && l.endsWith("*/")))
				.collect(Collectors.joining(""));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private void appendBulletin(PrintWriter pw, AvalancheBulletin bulletin, String color) {
		Region region = avalancheReport.getRegion();
		DangerRatingValue highestDangerRating = Objects.requireNonNullElse(bulletin.highestDangerRating(), DangerRatingValue.no_rating);

		pw.print(TABLE + " class=\"body-wrap\" bgcolor=\"#FFFFFF\">");
		pw.print("<tr>");
		pw.print("<td class=\"container\" style=\"padding: 15px 0;\" bgcolor=\"#FFFFFF\">");
		pw.print("<div class=\"content\">");
		pw.print(TABLE + ">");
		pw.print("<tr>");
		pw.print(dangerRatingColorCell(highestDangerRating, region));
		pw.print("</td>");
		pw.print("<td>");
		pw.print(TABLE + ">");
		pw.print("<tr>");
		pw.print("<td>");
		pw.format("<h2 %s>%s</h2>", getHeadlineStyle(highestDangerRating),
			lang.getCaamlBundleString("dangerRating." + highestDangerRating.name() + ".long"));
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");

		if (bulletin.hasDaytimeDependency()) {
			appendDaytime(pw, bulletin, ValidTimePeriod.earlier, DaytimeDependency.am, lang.getCaamlBundleString("validTimePeriod.earlier"));
			appendDaytime(pw, bulletin, ValidTimePeriod.later, DaytimeDependency.pm, lang.getCaamlBundleString("validTimePeriod.later"));
		} else {
			appendDaytime(pw, bulletin, ValidTimePeriod.all_day, DaytimeDependency.fd, null);
		}

		// special alert, takes the place of the travel advisory headline
		Optional<String> highlights = Optional.ofNullable(bulletin.getHighlights()).filter(s -> !s.isBlank());
		Optional<String> travelAdvisoryHighlights = highlights(bulletin.getTravelAdvisory()).filter(s -> !s.isBlank());
		Optional<String> travelAdvisoryComment = comment(bulletin.getTravelAdvisory()).filter(s -> !s.isBlank());
		if (travelAdvisoryHighlights.isPresent() || travelAdvisoryComment.isPresent()) {
			pw.print(TABLE + " style=\"width: 100%; background-color: #f6fafc;\">");
			pw.print("<tr>");
			pw.print("<td style=\"vertical-align: top; padding: 15px;\">");
			if (highlights.isPresent()) {
				pw.format("<h4 class=\"highlights\">%s</h4>", highlights.get());
			} else {
				pw.format("<h4>%s</h4>", travelAdvisoryHighlights.orElseGet(() -> lang.getCaamlBundleString("travelAdvisory.label")));
			}
			travelAdvisoryComment.ifPresent(text -> {
				pw.print("<ul>");
				Texts.lines(text).forEach(line -> pw.format("<li>%s</li>", line));
				pw.print("</ul>");
			});
			pw.print("</td>");
			pw.print("</tr>");
			pw.print("</table>");
		}

		pw.print(TABLE + " style=\"padding-left: 15px;\">");
		pw.print("<tr>");
		pw.print("<td style=\"vertical-align: top; padding-top: 15px;\">");
		if (highlights.isPresent() && travelAdvisoryHighlights.isEmpty() && travelAdvisoryComment.isEmpty()) {
			pw.format("<h4 class=\"highlights\">%s</h4>", highlights.get());
		}
		pw.format("<h4>%s</h4>", highlights(bulletin.getAvalancheActivity()).orElse(""));
		pw.format("<p>%s</p>", comment(bulletin.getAvalancheActivity()).orElse(""));
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");

		// snowpack structure / danger patterns / synopsis / tendency
		List<DangerPattern> dangerPatterns = dangerPatterns(bulletin);
		Optional<String> snowpackStructureComment = comment(bulletin.getSnowpackStructure());
		Optional<String> snowpackStructureHighlights = highlights(bulletin.getSnowpackStructure());
		Optional<String> tendencyComment = tendencyComment(bulletin);
		Optional<String> synopsisComment = comment(bulletin.getWeatherForecast());
		TendencyType tendency = tendency(bulletin);
		boolean hasTendency = tendency != null || tendencyComment.isPresent();
		boolean hasStructure = !dangerPatterns.isEmpty()
			|| snowpackStructureComment.isPresent() || snowpackStructureHighlights.isPresent();
		boolean hasSnowpackSection = hasStructure || hasTendency;

		String snowpackStructureHeadline = hasStructure ? lang.getCaamlBundleString("snowpack.label") : "";
		String snowpackStructureCommentText = hasStructure ? snowpackStructureComment.orElse("") : "";
		String dangerPatternsHeadline = hasStructure && !dangerPatterns.isEmpty() ? lang.getCaamlBundleString("dangerPattern.label") : "";

		if (hasSnowpackSection) {
			pw.print(TABLE + " style=\"width: 100%; background-color: #f6fafc;\">");
			pw.print("<tr>");
			pw.format("<td width=\"10\" bgcolor=\"#%s\" style=\"font-size: 0; line-height: 0;\">&nbsp;</td>", color);
			pw.print("<td style=\"vertical-align: top; padding: 15px;\">");
			pw.format("<h4>%s</h4>", snowpackStructureHeadline);
			pw.format("<h5 class=\"inline\">%s</h5>", dangerPatternsHeadline);
			if (hasStructure) {
				dangerPatterns.forEach(dangerPattern -> appendDangerPattern(pw, dangerPattern));
			}
			snowpackStructureHighlights.ifPresent(text -> pw.format("<h5>%s</h5>", text));
			pw.format("<p>%s</p>", snowpackStructureCommentText);
			if (synopsisComment.isPresent()) {
				pw.format("<h4 style=\"padding-top: 15px;\">%s</h4>", lang.getCaamlBundleString("synopsis.label"));
				pw.format("<p>%s</p>", synopsisComment.get());
			}
			if (hasTendency) {
				pw.format("<h4 style=\"padding-top: 15px;\">%s</h4>", lang.getCaamlBundleString("tendency.label"));
				appendTendency(pw, tendency);
				tendencyComment.ifPresent(comment -> pw.format("<p>%s</p>", comment));
			}
			pw.print("</td>");
			pw.print("</tr>");
			pw.print("</table>");
		}
		pw.print("</div>");
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");
	}

	private void appendDaytime(PrintWriter pw, AvalancheBulletin bulletin, ValidTimePeriod validTimePeriod,
			DaytimeDependency daytimeDependency, String heading) {
		Region region = avalancheReport.getRegion();
		String map = avalancheReport.getMapsUrl() + "/"
			+ MapUtil.filename(region, bulletin.getBulletinID(), daytimeDependency, false, MapImageFormat.jpg);

		pw.print(TABLE + " style=\"padding-left: 15px;\">");
		pw.print("<tr>");
		if (heading != null) {
			pw.print("<td colspan=\"3\" class=\"daytime-text-div\">");
			pw.format("<h2 class=\"daytime-text\">%s</h2>", heading);
			pw.print("</td>");
			pw.print("</tr>");
			pw.print("<tr>");
		}
		pw.format("<td style=\"width: 150px; padding-right: 10px; %s\">", ROW_BORDER);
		pw.format("<img width=\"150\" src=\"%s\" alt=\"%s\"/>", map, regions(bulletin));
		pw.print("</td>");
		pw.format("<td style=\"width: 60px; vertical-align: middle; %s\">", ROW_BORDER);
		pw.format("<img height=\"48\" width=\"60\" src=\"%s\" alt=\"%s\"/>", dangerRatingSymbol(bulletin, validTimePeriod),
			lang.getCaamlBundleString("dangerRating.label"));
		pw.print("</td>");
		pw.format("<td style=\"vertical-align: middle; padding-left: 10px; %s\">", ROW_BORDER);
		pw.format("<p class=\"small\"><b>%s</b></p>", lang.getElevationString(bulletin.dangerRatingElevation(validTimePeriod), true));
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");

		bulletin.avalancheProblems(validTimePeriod).forEach(problem -> appendAvalancheProblem(pw, problem));
	}

	private void appendAvalancheProblem(PrintWriter pw, AvalancheProblem problem) {
		Region region = avalancheReport.getRegion();
		String serverImagesUrl = region.getServerImagesUrl();
		AvalancheProblemType problemType = problem.getProblemType();
		String avalancheType = problem.albinaAvalancheType();

		String symbol = serverImagesUrl + eu.albina.model.enumerations.AvalancheProblem.getSymbolPath(problemType, false);
		String text = lang.getCaamlBundleString("avalancheProblem." + problemType.name());
		String link = getAvalancheProblemLink(lang, region, problemType);
		String aspects = serverImagesUrl + Aspect.getSymbolPath(org.caaml.v6.Aspect.bitmask(problem.aspects()), false);
		String elevationSymbol = serverImagesUrl + eu.albina.model.AvalancheProblem.getElevationSymbolPath(
			problem.upperBound() != null, problem.lowerBound() != null) + ".png";

		pw.print(TABLE + " style=\"padding-left: 15px;\">");
		pw.print("<tr>");
		pw.print(dangerRatingColorCell(problem.getDangerRatingValue(), region));
		pw.format("<td style=\"width: 70px; text-align: center; %s\">", PROBLEM_CELL);
		pw.format("<a href=\"%s\" target=\"_blank\">", link);
		pw.format("<img width=\"50\" src=\"%s\" alt=\"\"/>", symbol);
		pw.print("</a>");
		pw.format("<p class=\"small\">%s</p>", text);
		pw.print("</td>");
		pw.format("<td style=\"width: 70px; text-align: center; %s\">", PROBLEM_CELL);
		pw.format("<img width=\"60\" height=\"60\" src=\"%s\" alt=\"%s\"/>", aspects, aspectsText(problem));
		pw.print("</td>");
		pw.format("<td style=\"width: 80px; text-align: center; %s\">", PROBLEM_CELL);
		pw.format("<img width=\"80\" height=\"48\" src=\"%s\" alt=\"\"/>", elevationSymbol);
		pw.print("</td>");
		pw.format("<td style=\"width: 60px; %s\">", PROBLEM_CELL);
		appendElevationLimit(pw, lang.getElevationString(problem.upperBound(), true));
		appendElevationLimit(pw, lang.getElevationString(problem.lowerBound(), true));
		pw.print("</td>");
		pw.format("<td style=\"width: 30px; text-align: center; %s\">%s</td>", PROBLEM_CELL,
			avalancheType != null ? "\u2192" : "");
		pw.format("<td style=\"%s\">", PROBLEM_CELL);
		if (avalancheType != null) {
			pw.format("<p class=\"small\"><b>%s</b></p>", lang.getCaamlBundleString("avalancheType." + avalancheType));
		}
		EawsMatrixInformation.getMatrixParameters(lang, problem).forEach((label, value) ->
			pw.format("<p class=\"small\">%s: %s</p>", label, value));
		pw.print("</td>");
		pw.print("</tr>");
		pw.print("</table>");
	}

	private static void appendElevationLimit(PrintWriter pw, String elevation) {
		if (!elevation.isEmpty()) {
			pw.format("<p class=\"small\"><b>%s</b></p>", elevation);
		}
	}

	private static String regions(AvalancheBulletin bulletin) {
		return bulletin.getRegions().stream().map(org.caaml.v6.Region::getName).collect(Collectors.joining(", "));
	}

	private String aspectsText(AvalancheProblem problem) {
		return problem.aspects().stream()
			.map(aspect -> lang.getCaamlBundleString("aspect." + aspect.name()))
			.collect(Collectors.joining(", "));
	}

	private static List<DangerPattern> dangerPatterns(AvalancheBulletin bulletin) {
		return bulletin.dangerPatterns().stream()
			.map(DangerPattern::fromString)
			.filter(Objects::nonNull)
			.toList();
	}

	private static TendencyType tendency(AvalancheBulletin bulletin) {
		return bulletin.getTendency().stream()
			.map(org.caaml.v6.Tendency::getTendencyType)
			.filter(Objects::nonNull)
			.findFirst()
			.orElse(null);
	}

	private static Optional<String> tendencyComment(AvalancheBulletin bulletin) {
		return bulletin.getTendency().stream()
			.map(org.caaml.v6.Tendency::getHighlights)
			.filter(Objects::nonNull)
			.findFirst();
	}

	private static Optional<String> highlights(Texts texts) {
		return Optional.ofNullable(texts).map(Texts::getHighlights);
	}

	private static Optional<String> comment(Texts texts) {
		return Optional.ofNullable(texts).map(Texts::getComment);
	}

	private String dangerRatingSymbol(AvalancheBulletin bulletin, ValidTimePeriod validTimePeriod) {
		return avalancheReport.getRegion().getServerImagesUrl() + "warning_pictos/color/level_"
			+ DangerRatingValue.level(bulletin.dangerRating(validTimePeriod, false)) + "_"
			+ DangerRatingValue.level(bulletin.dangerRating(validTimePeriod, true)) + ".png";
	}

	/**
	 * The coloured bar in front of a bulletin or an avalanche problem. An empty cell collapses in
	 * Outlook, hence the space.
	 */
	private static String dangerRatingColorCell(DangerRatingValue dangerRating, Region region) {
		if (DangerRatingValue.level(dangerRating) == 0) {
			return "<td width=\"10\" style=\"font-size: 0; line-height: 0;\">&nbsp;</td>";
		}
		String background = dangerRating == DangerRatingValue.very_high
			? " background=\"" + region.getServerImagesUrl() + "bg_checkered.png\""
			: "";
		return String.format("<td width=\"10\" bgcolor=\"%s\"%s style=\"font-size: 0; line-height: 0;\">&nbsp;</td>",
			dangerRating.color(), background);
	}

	/** The light colours of the low danger levels are legible as a background only. */
	private static String getHeadlineStyle(DangerRatingValue dangerRating) {
		String color = dangerRating.level() >= 3
			? "color: " + dangerRating.color()
			: "color: #565F61; background-color: " + dangerRating.color();
		return String.format("style=\"padding-left: 15px; %s;\"", color);
	}

	private void appendTendency(PrintWriter pw, TendencyType tendency) {
		if (tendency == null) {
			return;
		}
		pw.format("<p><b>%s</b> %s</p>", lang.getCaamlBundleString("tendency." + tendency.name()),
			avalancheReport.getTendencyDate(lang));
	}

	private void appendDangerPattern(PrintWriter pw, DangerPattern dangerPattern) {
		if (dangerPattern == null) {
			return;
		}
		pw.format("<a href=\"%s\" target=\"_blank\"><span class=\"danger-pattern\">%s</span></a>",
			getDangerPatternLink(lang, avalancheReport.getRegion(), dangerPattern),
			dangerPattern.toString(lang.getLocale()));
	}

}
