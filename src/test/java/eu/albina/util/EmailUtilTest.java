// SPDX-License-Identifier: AGPL-3.0-or-later
package eu.albina.util;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

import eu.albina.AvalancheBulletinTestUtils;
import eu.albina.RegionTestUtils;
import eu.albina.model.LocalServerInstance;
import eu.albina.model.Region;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.common.io.Resources;

import eu.albina.model.AvalancheBulletin;
import eu.albina.model.AvalancheReport;
import eu.albina.model.enumerations.DangerRating;
import eu.albina.model.enumerations.LanguageCode;

@MicronautTest
public class EmailUtilTest {

	@Inject
	AvalancheBulletinTestUtils avalancheBulletinTestUtils;

	@Inject
	RegionTestUtils regionTestUtils;

	private LocalServerInstance serverInstanceEuregio;
	private LocalServerInstance serverInstanceAran;
	private Region regionEuregio;
	private Region regionVorarlberg;
	private Region regionTyrol;
	private Region regionAran;

	@BeforeEach
	public void setUp() throws IOException {
		serverInstanceEuregio = new LocalServerInstance(false, false, "/mnt/bulletins/", null, "/mnt/simple_local/", null, null);
		serverInstanceAran = new LocalServerInstance(false, false, "/mnt/albina_files_local/", null, "/mnt/simple_local/", null, null);
		regionEuregio = regionTestUtils.regionEuregio();
		regionVorarlberg = regionTestUtils.regionVorarlberg();
		regionTyrol = regionTestUtils.regionTyrol();
		regionAran = regionTestUtils.regionAran();
	}

	private static void assertResourceEquals(String resourceName, String html) throws IOException {
		String expected = Resources.toString(Resources.getResource(resourceName), StandardCharsets.UTF_8);
		// java.nio.file.Files.writeString(java.nio.file.Path.of("src/test/resources/" + resourceName), html);
		Assertions.assertEquals(expected.trim(), html.trim());
	}

	@Test
	public void createBulletinEmailHtml() throws Exception {
		final URL resource = Resources.getResource("2019-01-17.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionTyrol, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de).replace("\n", "");
		assertResourceEquals("2019-01-17.mail.html", html);
	}

	@Test
	public void createBulletinEmailHtmlAran() throws Exception {
		final URL resource = Resources.getResource("lauegi.report-2021-12-10/2021-12-10.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionAran, serverInstanceAran);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.en).replace("\n", "");
		assertResourceEquals("lauegi.report-2021-12-10/2021-12-10.mail.html", html);
	}

	@Test
	public void createBulletinEmailHtml2026() throws Exception {
		final URL resource = Resources.getResource("2026-04-13.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionEuregio, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de).replace("\n", "");
		assertResourceEquals("2026-04-13.mail.html", html);
	}

	@Test
	public void createBulletinEmailHtmlVorarlberg() throws Exception {
		final URL resource = Resources.getResource("2026-04-13.AT-08.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionVorarlberg, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de).replace("\n", "");
		assertResourceEquals("2026-04-13.AT-08.mail.html", html);
	}

	@Test
	public void createBulletinEmailHtml2021() throws Exception {
		final URL resource = Resources.getResource("2021-12-01.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionTyrol, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de).replace("\n", "");
		assertResourceEquals("2021-12-01.mail.html", html);
	}

	@Test
	public void createBulletinEmailHtmlWithoutDangerRating() throws Exception {
		final URL resource = Resources.getResource("2019-01-17.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		bulletins.forEach(bulletin -> {
			bulletin.getForenoon().setHasElevationDependency(false);
			bulletin.getForenoon().setDangerRatingAbove(DangerRating.missing);
			bulletin.getForenoon().setDangerRatingBelow(null);
		});
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionTyrol, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de);
		Assertions.assertTrue(html.contains("warning_pictos/color/level_0_0.png"), "level_0_0");
		Assertions.assertTrue(html.contains("Keine Beurteilung"), "Keine Beurteilung");
		Assertions.assertFalse(html.contains("bgcolor=\"#969696\""), "no colour bar");
	}

	@Test
	public void createBulletinEmailHtmlWithSnowpackStructureHighlights() throws Exception {
		final URL resource = Resources.getResource("2019-01-17.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		bulletins.forEach(bulletin -> bulletin.setSnowpackStructureHighlights(bulletin.getAvActivityHighlights()));
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionTyrol, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de);
		String highlights = bulletins.getFirst().getAvActivityHighlightsIn(LanguageCode.de).orElseThrow();
		Assertions.assertTrue(html.contains("<h5>" + highlights + "</h5>"), "snowpack structure highlights");
	}

	@Test
	public void createBulletinEmailHtmlWithTravelAdvisory() throws Exception {
		final URL resource = Resources.getResource("2019-01-17.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		bulletins.forEach(bulletin -> {
			bulletin.setTravelAdvisoryHighlights(bulletin.getAvActivityHighlights());
			bulletin.setTravelAdvisoryComment(bulletin.getAvActivityComment());
		});
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionTyrol, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de);
		String highlights = bulletins.getFirst().getAvActivityHighlightsIn(LanguageCode.de).orElseThrow();
		Assertions.assertTrue(html.contains("<h4>" + highlights + "</h4>"), "travel advisory highlights");
		Assertions.assertFalse(html.contains("Gelände- und Tourenhinweise"), "no generic label");
	}

	@Test
	public void createBulletinEmailHtmlWithTravelAdvisoryComment() throws Exception {
		final URL resource = Resources.getResource("2019-01-17.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		bulletins.forEach(bulletin -> bulletin.setTravelAdvisoryComment(bulletin.getAvActivityComment()));
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionTyrol, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de);
		Assertions.assertTrue(html.contains("<h4>Gelände- und Tourenhinweise</h4><ul><li>"), "generic label, followed by bullets");
	}

	@Test
	public void createBulletinEmailHtmlWithTravelAdvisoryAndHighlights() throws Exception {
		final URL resource = Resources.getResource("2019-01-17.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		bulletins.forEach(bulletin -> {
			bulletin.setHighlights(bulletin.getAvActivityHighlights());
			bulletin.setTravelAdvisoryComment(bulletin.getAvActivityComment());
		});
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionTyrol, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de);
		String highlights = bulletins.getFirst().getAvActivityHighlightsIn(LanguageCode.de).orElseThrow();
		String alert = "<h4 class=\"highlights\">" + highlights + "</h4>";
		Assertions.assertTrue(html.contains(alert), "special alert as travel advisory headline");
		Assertions.assertFalse(html.contains("Gelände- und Tourenhinweise"), "no generic label");
	}

	/** Outlook renders neither of these, so the mail must not depend on them. */
	@Test
	public void outlookCompatibility() throws Exception {
		final URL resource = Resources.getResource("2026-04-13.json");
		final List<AvalancheBulletin> bulletins = avalancheBulletinTestUtils.readBulletins(resource);
		final AvalancheReport avalancheReport = AvalancheReport.of(bulletins, regionEuregio, serverInstanceEuregio);
		String html = EmailUtil.createBulletinEmailHtml(avalancheReport, LanguageCode.de);
		for (String unsupported : List.of("display: flex", "display: grid", "var(--", "data:image", ".webp")) {
			Assertions.assertFalse(html.contains(unsupported), unsupported);
		}
		Assertions.assertEquals(
			html.split("<table", -1).length,
			html.split("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\"", -1).length,
			"every layout table needs the presentational attributes");
		Assertions.assertEquals(
			html.split("<img", -1).length,
			html.split(" alt=\"", -1).length,
			"every image needs an alt attribute");
	}

	@Test
	public void langTest() {
		Assertions.assertEquals("Alle Höhenlagen", LanguageCode.de.getCaamlBundleString("elevation.all"));
		Assertions.assertEquals("Tutte le quote", LanguageCode.it.getCaamlBundleString("elevation.all"));
		Assertions.assertEquals("All elevations", LanguageCode.en.getCaamlBundleString("elevation.all"));
	}

	@Test
	public void makeImagesResponsive() {
		String html = "<figure class=\"wp-block-image size-large\"><img decoding=\"async\" width=\"1024\" height=\"683\" "
			+ "src=\"https://blog.example/a-1024x683.jpg\" alt=\"\" srcset=\"https://blog.example/a-300x200.jpg 300w, https://blog.example/a-1024x683.jpg 1024w\" "
			+ "sizes=\"(max-width: 1024px) 100vw, 1024px\" /></figure>"
			+ "<div id=\"attachment_1\" style=\"width: 1034px\" class=\"wp-caption\"><img src=\"b.jpg\" width=\"300\" style=\"border:0\"></div>"
			+ "<p><img src=\"c.jpg\"/></p>";
		Assertions.assertEquals(
			"<figure class=\"wp-block-image size-large\"><img decoding=\"async\" src=\"https://blog.example/a-1024x683.jpg\" alt=\"\" "
				+ "width=\"600\" style=\"max-width:100%;height:auto;\" /></figure>"
				+ "<div id=\"attachment_1\" style=\"max-width:1034px;width:100%\" class=\"wp-caption\"><img src=\"b.jpg\" style=\"border:0;max-width:100%;height:auto;\" width=\"300\"></div>"
				+ "<p><img src=\"c.jpg\" width=\"600\" style=\"max-width:100%;height:auto;\" /></p>",
			EmailUtil.makeImagesResponsive(html));
	}

	@Test
	public void makeImagesResponsiveGallery() {
		String html = "<p>before</p><figure class=\"wp-block-gallery has-nested-images columns-default is-cropped wp-block-gallery-1 is-layout-flex wp-block-gallery-is-layout-flex\">\n"
			+ "<figure class=\"wp-block-image size-large\"><img loading=\"lazy\" decoding=\"async\" width=\"1296\" height=\"1920\" data-id=\"293\" src=\"a.jpg\" alt=\"\" class=\"wp-image-293\" "
			+ "srcset=\"a-640x482.jpg 640w, a-2048x1542.jpg 2048w\" sizes=\"auto, (max-width: 1920px) 100vw, 1920px\" /></figure>\n"
			+ "<figure class=\"wp-block-image size-large\"><img width=\"1920\" height=\"1446\" src=\"b.jpg\" alt=\"\" /><figcaption class=\"wp-element-caption\">Snow</figcaption></figure>\n"
			+ "<figure class=\"wp-block-image size-large\"><img width=\"200\" height=\"100\" src=\"c.jpg\" alt=\"\" /></figure>\n"
			+ "<figcaption class=\"blocks-gallery-caption wp-element-caption\">Gallery</figcaption></figure>\n<p class=\"wp-block-paragraph\"></p>";
		String cell = "<td width=\"50%\" valign=\"top\" style=\"width: 50%; padding: 5px; vertical-align: top;\">";
		Assertions.assertEquals(
			"<p>before</p><table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" style=\"width: 100%; margin-bottom: 10px;\">"
				+ "<tr>" + cell + "<img loading=\"lazy\" decoding=\"async\" data-id=\"293\" src=\"a.jpg\" alt=\"\" class=\"wp-image-293\" style=\"max-width:100%;height:auto;\" width=\"290\" /></td>"
				+ cell + "<img src=\"b.jpg\" alt=\"\" style=\"max-width:100%;height:auto;\" width=\"290\" /><p class=\"small\" style=\"font-size: 12px; margin: 5px 0 0;\">Snow</p></td></tr>"
				+ "<tr>" + cell + "<img src=\"c.jpg\" alt=\"\" style=\"max-width:100%;height:auto;\" width=\"200\" /></td>" + cell + "&nbsp;</td></tr>"
				+ "<tr><td colspan=\"2\" style=\"padding: 5px;\"><p class=\"small\" style=\"font-size: 12px; margin: 0;\">Gallery</p></td></tr></table>"
				+ "\n<p class=\"wp-block-paragraph\"></p>",
			EmailUtil.makeImagesResponsive(html));
	}
}
