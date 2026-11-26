// SPDX-License-Identifier: AGPL-3.0-or-later
package eu.albina.util;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.caaml.v6.Texts;

import com.google.common.io.Resources;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.colors.WebColors;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfArray;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfDocumentInfo;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfString;
import com.itextpdf.kernel.pdf.PdfViewerPreferences;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.WriterProperties;
import com.itextpdf.kernel.pdf.action.PdfAction;
import com.itextpdf.kernel.pdf.annot.PdfLinkAnnotation;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.event.AbstractPdfDocumentEvent;
import com.itextpdf.kernel.pdf.event.AbstractPdfDocumentEventHandler;
import com.itextpdf.kernel.pdf.event.PdfDocumentEvent;
import com.itextpdf.layout.Canvas;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.AreaBreak;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Div;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.ListItem;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.layout.LayoutArea;
import com.itextpdf.layout.properties.BorderCollapsePropertyValue;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;
import com.itextpdf.layout.renderer.DocumentRenderer;

import eu.albina.map.MapImageFormat;
import eu.albina.map.MapUtil;
import eu.albina.model.AvalancheBulletin;
import eu.albina.model.AvalancheBulletinDaytimeDescription;
import eu.albina.model.AvalancheProblem;
import eu.albina.model.AvalancheReport;
import eu.albina.model.Region;
import eu.albina.model.enumerations.Aspect;
import eu.albina.model.enumerations.BulletinStatus;
import eu.albina.model.enumerations.DangerPattern;
import eu.albina.model.enumerations.DangerRating;
import eu.albina.model.enumerations.DaytimeDependency;
import eu.albina.model.enumerations.LanguageCode;

public class PdfUtil {

	private static final Logger logger = LoggerFactory.getLogger(PdfUtil.class);

	public static final Color blackColor = ColorConstants.BLACK;
	public static final Color greyDarkColor = new DeviceRgb(85, 95, 96);
	public static final Color whiteColor = ColorConstants.WHITE;
	public static final Color greyVeryLightColor = new DeviceRgb(230, 238, 242);
	public static final Color greyVeryVeryLightColor = new DeviceRgb(242, 247, 250);
	public static final Color redColor = ColorConstants.RED;

	public static final Color dangerLevel1Color = new DeviceRgb(197, 255, 118);
	public static final Color dangerLevel2Color = new DeviceRgb(255, 255, 70);
	public static final Color dangerLevel3Color = new DeviceRgb(255, 152, 44);
	public static final Color dangerLevel4Color = new DeviceRgb(255, 0, 23);
	public static final Color dangerLevel5ColorRed = new DeviceRgb(255, 0, 23);
	public static final Color dangerLevel5ColorBlack = new DeviceRgb(0, 0, 0);

	public static final Color blueColorBw = new DeviceRgb(142, 142, 142);
	public static final Color dangerLevel1ColorBw = new DeviceRgb(239, 239, 239);
	public static final Color dangerLevel2ColorBw = new DeviceRgb(216, 216, 216);
	public static final Color dangerLevel3ColorBw = new DeviceRgb(176, 176, 176);
	public static final Color dangerLevel4ColorBw = new DeviceRgb(136, 136, 136);
	public static final Color dangerLevel5ColorRedBw = new DeviceRgb(136, 136, 136);
	public static final Color dangerLevel5ColorBlackBw = new DeviceRgb(70, 70, 70);
	public static final Color greyVeryLightColorBw = new DeviceRgb(234, 234, 234);
	public static final Color greyVeryVeryLightColorBw = new DeviceRgb(246, 246, 246);

	private PdfFont openSansRegularFont;
	private PdfFont openSansBoldFont;
	private PdfFont openSansLightFont;
	protected final AvalancheReport avalancheReport;
	private final LanguageCode lang;
	private final boolean grayscale;

	public PdfUtil(AvalancheReport avalancheReport, LanguageCode lang, boolean grayscale) {
		this.avalancheReport = avalancheReport;
		this.lang = lang;
		this.grayscale = grayscale;
	}

	public Path createPdf() throws IOException {
		Path path = getPath();
		Files.createDirectories(path.getParent());
		logger.info("Creating PDF {}", path);

		try (PdfWriter writer = new PdfWriter(path.toString(), new WriterProperties().addXmpMetadata());
			 PdfDocument pdf = new PdfDocument(writer);
			 Document document = new Document(pdf)) {
			pdf.setTagged();
			pdf.getCatalog().setLang(new PdfString(lang.toString()));
			pdf.getCatalog().setViewerPreferences(new PdfViewerPreferences().setDisplayDocTitle(true));
			PdfDocumentInfo info = pdf.getDocumentInfo();
			info.setTitle(avalancheReport.getRegion().getWebsiteName(lang));

			openSansRegularFont = createFont("fonts/open-sans/OpenSans-Regular.ttf");
			openSansBoldFont = createFont("fonts/open-sans/OpenSans-Bold.ttf");
			openSansLightFont = createFont("fonts/open-sans/OpenSans-Light.ttf");

			pdf.addEventHandler(PdfDocumentEvent.END_PAGE, new AbstractPdfDocumentEventHandler() {
				@Override
				protected void onAcceptedEvent(AbstractPdfDocumentEvent event) {
					addHeaderFooter((PdfDocumentEvent) event);
				}
			});
			document.setRenderer(new DocumentRenderer(document));
			document.setMargins(110, 30, 60, 50);

			if (avalancheReport.getRegion().isPdfCompactLayout()) {
				createCompactFrontPage(document);
			} else {
				createPdfFrontPage(pdf);
			}
			for (AvalancheBulletin bulletin : avalancheReport.getBulletins()) {
				document.add(new AreaBreak());
				createPdfBulletinPage(bulletin, document);
			}

			return path;
		}
	}

	private void addHeaderFooter(PdfDocumentEvent docEvent) {
		PdfDocument pdfDoc = docEvent.getDocument();
		PdfPage page = docEvent.getPage();
		Rectangle pageSize = page.getPageSize();
		PdfCanvas pdfCanvas = new PdfCanvas(page.newContentStreamBefore(), page.getResources(), pdfDoc);

		Region region = avalancheReport.getRegion();
		Color blue = grayscale ? blueColorBw : PdfUtil.getColor(region.getPdfColor());

		// Add headline
		String headline = region.getWebsiteName(lang);
		pdfCanvas.beginText().setFontAndSize(openSansLightFont, 14).moveText(20, pageSize.getTop() - 40)
			.setColor(greyDarkColor, true).showText(headline).endText();
		String websiteUrl = region.getWebsiteUrl(lang);
		if (!websiteUrl.isEmpty()) {
			float headlineWidth = openSansLightFont.getWidth(headline, 14);
			Rectangle headlineRectangle = new Rectangle(20, pageSize.getTop() - 44, headlineWidth, 18);
			page.addAnnotation(new PdfLinkAnnotation(headlineRectangle)
				.setAction(PdfAction.createURI(websiteUrl))
				.setBorder(new PdfArray(new float[]{0, 0, 0})));
		}
		String date = avalancheReport.getDate(lang);
		if (BulletinStatus.isDraftOrUpdated(avalancheReport.getStatus())) {
			String preview = lang.getBundleString("preview");
			pdfCanvas.beginText().setFontAndSize(openSansBoldFont, 16).moveText(20, pageSize.getTop() - 60)
				.setColor(redColor, true).showText(date + preview).endText();
		} else {
			pdfCanvas.beginText().setFontAndSize(openSansBoldFont, 16).moveText(20, pageSize.getTop() - 60)
				.setColor(blue, true).showText(date).endText();
		}

		String publicationDate = avalancheReport.getPublicationDate(lang);
		if (!publicationDate.isEmpty()) {
			if (avalancheReport.isUpdate())
				pdfCanvas.beginText().setFontAndSize(openSansRegularFont, 8).moveText(20, pageSize.getTop() - 75)
					.setColor(greyDarkColor, true).showText(lang.getBundleString("updated") + publicationDate)
					.endText();
			else
				pdfCanvas.beginText().setFontAndSize(openSansRegularFont, 8).moveText(20, pageSize.getTop() - 75)
					.setColor(greyDarkColor, true).showText(lang.getBundleString("published") + publicationDate)
					.endText();
		}

		Canvas canvas = new Canvas(pdfCanvas, page.getPageSize());

		// Add copyright
		String copyright = "";
		pdfCanvas.beginText().setFontAndSize(openSansRegularFont, 8).moveText(20, 20).setColor(blue, true)
			.showText(copyright).endText();

		// the compact layout has the link on the left and the footer logo on the right
		boolean compact = region.isPdfCompactLayout();
		Rectangle buttonRectangle = new Rectangle(compact ? 20 : pageSize.getWidth() - 150, 12, 130, 24);
		pdfCanvas.rectangle(buttonRectangle).setColor(blue, true).fill();
		pdfCanvas.beginText().setFontAndSize(openSansBoldFont, 8)
			.moveText(buttonRectangle.getLeft() + 15, buttonRectangle.getBottom() + 9)
			.setColor(whiteColor, true).showText(websiteUrl).endText();

		// Draw lines
		pdfCanvas.setLineWidth(1).setStrokeColor(blue).moveTo(0, pageSize.getHeight() - 90)
			.lineTo(pageSize.getWidth(), pageSize.getHeight() - 90).stroke();
		pdfCanvas.setLineWidth(1).setStrokeColor(blue).moveTo(0, 48).lineTo(pageSize.getWidth(), 48).stroke();

		// Add CI
		Image ciImg;
		if (grayscale)
			ciImg = PdfUtil.this.getImage(region.getImageColorbarBwPath());
		else
			ciImg = PdfUtil.this.getImage(region.getImageColorbarColorPath());
		ciImg.scaleAbsolute(pageSize.getWidth(), 4);
		ciImg.setFixedPosition(0, pageSize.getHeight() - 4);
		canvas.add(ciImg);

		// Add logo
		Image logoImg;
		if (grayscale)
			logoImg = PdfUtil.this.getImage(region.getLogoBwPath());
		else
			logoImg = PdfUtil.this.getImage(region.getLogoPath());
		logoImg.scaleToFit(130, 55);
		logoImg.setFixedPosition(Math.min(pageSize.getWidth() - 110, pageSize.getWidth() - 20 - logoImg.getImageScaledWidth()),
			pageSize.getHeight() - 75);
		canvas.add(logoImg);

		// Add secondary logo
		if (region.isPdfFooterLogo()) {
			Image footerImg = PdfUtil.this.getImage(grayscale ? region.getPdfFooterLogoBwPath() : region.getPdfFooterLogoColorPath());
			footerImg.scaleToFit(213, 40);
			footerImg.setFixedPosition(compact ? pageSize.getWidth() - 20 - footerImg.getImageScaledWidth() : 15,
				5 + (40 - footerImg.getImageScaledHeight()) / 2);
			canvas.add(footerImg);
		}

		// Add page number
		int pageNumber = docEvent.getDocument().getPageNumber(page);
		String pageText = MessageFormat.format(lang.getBundleString("pdf.page-number"), pageNumber);
		double width = openSansRegularFont.getContentWidth(new PdfString(pageText)) * 0.001f * 12 / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansRegularFont, 9)
			.moveText(pageSize.getWidth() / 2f - width / 2f, 20).setColor(greyDarkColor, true).showText(pageText)
			.endText();

		canvas.close();
		pdfCanvas.release();
	}

	public Path getPath() {
		final String filename = String.format("%s_%s_%s%s.pdf",
			avalancheReport.getValidityDateString(),
			avalancheReport.getRegion().getId(),
			lang.toString(),
			grayscale ? "_bw" : "");
		return avalancheReport.getPdfDirectory().resolve(filename);
	}

	public static PdfFont createFont(String resource) throws IOException {
		final byte[] ttf = Resources.toByteArray(Resources.getResource(resource));
		return PdfFontFactory.createFont(ttf, PdfEncodings.WINANSI);
	}

	/**
	 * Create PDFs for each province (TN, BZ, TI) containing an overview map and the
	 * detailed information about each aggregated region touching the province.
	 */
	public static void createRegionPdfs(AvalancheReport avalancheReport) {
		if (avalancheReport.getBulletins().isEmpty()) {
			return;
		}
		for (LanguageCode lang : avalancheReport.getRegion().getEnabledLanguages()) {
			try {
				logger.info("Creating PDF for region {}, language {}", avalancheReport.getRegion().getId(), lang);
				new PdfUtil(avalancheReport, lang, false).createPdf();
				new PdfUtil(avalancheReport, lang, true).createPdf();
			} catch (IOException e) {
				logger.error("PDF could not be created", e);
			}
		}
	}

	protected static Color getColor(String hex) {
		return WebColors.getRGBColor(hex);
	}

	/**
	 * One card per bulletin: danger rating, map and symbols like on the bulletin page (forenoon and afternoon if
	 * daytime dependent) and a key sentence, the special alert or else the travel advisory.
	 */
	private Div createBulletinOverview() throws MalformedURLException {
		Div overview = new Div();
		for (AvalancheBulletin bulletin : avalancheReport.getBulletins()) {
			DangerRating dangerRating = bulletin.getHighestDangerRating();
			Cell dangerRatingCell = new Cell()
				.add(new Paragraph(dangerRating.toString(lang.getLocale(), true))
					.setFont(openSansBoldFont).setFontSize(12).setMultipliedLeading(1.f).setMargin(0).setMarginBottom(4)
					.setFontColor(getDangerRatingTextColor(dangerRating, grayscale))
					.setBackgroundColor(getDangerRatingBackgroundColor(dangerRating, grayscale)))
				.setBorder(Border.NO_BORDER).setBorderLeft(new SolidBorder(getDangerRatingColor(dangerRating, grayscale), 4))
				.setPaddingLeft(8).setPaddingTop(2).setPaddingBottom(2);
			List<DaytimeDependency> daytimes = bulletin.isHasDaytimeDependency()
				? List.of(DaytimeDependency.am, DaytimeDependency.pm)
				: List.of(DaytimeDependency.fd);
			for (DaytimeDependency daytimeDependency : daytimes) {
				if (daytimeDependency != DaytimeDependency.fd) {
					dangerRatingCell.add(new Paragraph(getDaytimeLabel(daytimeDependency))
						.setFont(openSansBoldFont).setFontSize(7).setFontColor(greyDarkColor).setMargin(0));
				}
				Image map = new Image(ImageDataFactory.create(getMapImage(daytimeDependency, bulletin)));
				map.getAccessibilityProperties().setAlternateDescription(String.join(", ", bulletin.getPublishedRegions()));
				map.scaleToFit(100, 100);
				dangerRatingCell.add(new Table(new float[]{105, 140}).setBorder(Border.NO_BORDER)
					.addCell(new Cell().add(map).setBorder(Border.NO_BORDER).setPadding(0).setVerticalAlignment(VerticalAlignment.MIDDLE))
					.addCell(new Cell().add(createSymbols(bulletin, daytimeDependency == DaytimeDependency.pm))
						.setBorder(Border.NO_BORDER).setPadding(0).setVerticalAlignment(VerticalAlignment.MIDDLE)));
			}
			overview.add(new Table(new float[]{265, 250}).setBorder(Border.NO_BORDER).setMarginBottom(12).setKeepTogether(true)
				.addCell(dangerRatingCell)
				.addCell(new Cell().add(createKeySentence(bulletin))
					.setBorder(Border.NO_BORDER).setPaddingLeft(10).setVerticalAlignment(VerticalAlignment.MIDDLE)));
		}
		return overview;
	}

	private Div createKeySentence(AvalancheBulletin bulletin) {
		Optional<String> highlights = bulletin.getHighlightsIn(lang);
		if (highlights.isPresent()) {
			return new Div()
				.add(new Paragraph(lang.getBundleString("pdf.special-alert").toUpperCase(lang.getLocale()))
					.setFont(openSansBoldFont).setFontSize(7).setFontColor(grayscale ? blackColor : redColor)
					.setCharacterSpacing(0.5f).setMargin(0))
				.add(createSpecialAlert(highlights.get()).setMargin(0));
		}
		Paragraph paragraph = new Paragraph().setFontSize(9).setMultipliedLeading(1.1f).setMargin(0);
		Optional<String> travelAdvisoryHighlights = bulletin.getTravelAdvisoryHighlightsIn(lang);
		Optional<String> travelAdvisoryComment = bulletin.getTravelAdvisoryCommentIn(lang);
		if (travelAdvisoryHighlights.isEmpty() && travelAdvisoryComment.isEmpty()) {
			return new Div();
		}
		// same title as on the bulletin page
		String title = travelAdvisoryHighlights.map(this::replaceLinebreaks)
			.orElseGet(() -> lang.getCaamlBundleString("travelAdvisory.label"));
		Div div = new Div().add(new Paragraph(title).setFont(openSansBoldFont).setFontSize(9).setFontColor(blackColor)
			.setMultipliedLeading(1.1f).setMargin(0));
		travelAdvisoryComment.ifPresent(text -> div.add(paragraph.setMarginTop(3)
			.add(Texts.lines(text).stream().map(line -> "• " + line).collect(Collectors.joining("\n")))
			.setFont(openSansRegularFont).setFontColor(blackColor)));
		return div;
	}

	private Paragraph createSpecialAlert(String text) {
		return new Paragraph(replaceLinebreaks(text)).setFont(openSansBoldFont).setFontSize(9)
			.setFontColor(grayscale ? blackColor : redColor).setMultipliedLeading(1.1f);
	}

	private String getDaytimeLabel(DaytimeDependency daytimeDependency) {
		return lang.getCaamlBundleString(daytimeDependency == DaytimeDependency.pm ? "validTimePeriod.later" : "validTimePeriod.earlier");
	}

	private void createPdfBulletinPage(AvalancheBulletin avalancheBulletin, Document document) throws IOException {
		final Color blue = grayscale ? blueColorBw : getColor(avalancheReport.getRegion().getPdfColor());
		final Color greyVeryLight = grayscale ? greyVeryLightColorBw : greyVeryLightColor;
		final Color greyVeryVeryLight = grayscale ? greyVeryVeryLightColorBw : greyVeryVeryLightColor;

		// the compact layout uses the type scale of the overview on the first page
		boolean compact = avalancheReport.getRegion().isPdfCompactLayout();
		float fontSizeDangerRating = compact ? 12 : 14;
		float fontSizeHeadline = compact ? 12 : 14;
		float fontSizeHighlights = compact ? 11 : 14;
		float fontSizeText = compact ? 9 : 10;
		float marginTopHeadline = compact ? 6 : 10;
		float leadingHeadline = 1.f;
		float leadingText = compact ? 1.15f : 1.2f;
		float paddingLeft = 10.f;
		float regionMapSize = 100;

		float[] columnWidths = { 1 };
		Table table = new Table(columnWidths).setBorder(null);
		table.setWidth(UnitValue.createPercentValue(100));
		Cell cell;

		Paragraph dangerRatingHeadline = new Paragraph(
				avalancheBulletin.getHighestDangerRating().toString(lang.getLocale(), true)).setFont(openSansBoldFont)
						.setFontSize(fontSizeDangerRating)
						.setFontColor(getDangerRatingTextColor(avalancheBulletin.getHighestDangerRating(), grayscale))
						.setMultipliedLeading(leadingHeadline);
		cell = new Cell(1, 1).add(dangerRatingHeadline);
		cell.setBackgroundColor(getDangerRatingBackgroundColor(avalancheBulletin.getHighestDangerRating(), grayscale));
		cell.setTextAlignment(TextAlignment.LEFT);
		cell.setPaddingLeft(paddingLeft);
		cell.setBorder(Border.NO_BORDER);
		cell.setBorderLeft(
				new SolidBorder(getDangerRatingColor(avalancheBulletin.getHighestDangerRating(), grayscale), 4));
		table.addCell(cell);

		// travel advisory, the special alert takes the place of its headline
		Optional<String> highlights = avalancheBulletin.getHighlightsIn(lang);
		Optional<String> travelAdvisoryHighlights = avalancheBulletin.getTravelAdvisoryHighlightsIn(lang);
		Optional<String> travelAdvisoryComment = avalancheBulletin.getTravelAdvisoryCommentIn(lang);
		if (travelAdvisoryHighlights.isPresent() || travelAdvisoryComment.isPresent()) {
			String headlineText = highlights.or(() -> travelAdvisoryHighlights).map(this::replaceLinebreaks)
				.orElseGet(() -> lang.getCaamlBundleString("travelAdvisory.label"));
			Color headlineColor = highlights.isPresent()
				? getDangerRatingTextColor(avalancheBulletin.getHighestDangerRating(), grayscale) : blackColor;
			Paragraph headline = highlights.isPresent() && compact
				? createSpecialAlert(highlights.get()).setMarginTop(marginTopHeadline)
				: new Paragraph(headlineText)
				.setFont(openSansRegularFont).setFontSize(fontSizeHeadline).setFontColor(headlineColor).setMarginTop(marginTopHeadline)
				.setMultipliedLeading(leadingHeadline);
			Cell c = new Cell(1, 1).add(headline);
			c.setTextAlignment(TextAlignment.LEFT);
			c.setPaddingLeft(paddingLeft);
			c.setBorder(Border.NO_BORDER);
			c.setBorderLeft(new SolidBorder(blue, 4));
			c.setBackgroundColor(greyVeryVeryLight);
			table.addCell(c);

			travelAdvisoryComment.ifPresent(text -> {
				com.itextpdf.layout.element.List list = new com.itextpdf.layout.element.List()
					.setListSymbol("•").setSymbolIndent(5)
					.setFont(openSansRegularFont).setFontSize(fontSizeText).setFontColor(blackColor);
				Texts.lines(text).forEach(line -> {
					ListItem item = new ListItem();
					item.add(new Paragraph(line).setMultipliedLeading(leadingText).setMargin(0));
					list.add(item);
				});
				Cell commentCell = new Cell(1, 1).add(list);
				commentCell.setTextAlignment(TextAlignment.LEFT);
				commentCell.setPaddingLeft(paddingLeft);
				commentCell.setBorder(Border.NO_BORDER);
				commentCell.setBorderLeft(new SolidBorder(blue, 4));
				commentCell.setBackgroundColor(greyVeryVeryLight);
				table.addCell(commentCell);
			});
		} else {
			highlights.ifPresent(text -> {
				Paragraph paragraph = compact
					? createSpecialAlert(text)
					: new Paragraph(replaceLinebreaks(text)).setFont(openSansRegularFont)
					.setFontSize(14)
					.setFontColor(getDangerRatingTextColor(avalancheBulletin.getHighestDangerRating(), grayscale))
					.setMultipliedLeading(leadingText);
				Cell c = new Cell(1, 1).add(paragraph.setMarginBottom(5));
				c.setTextAlignment(TextAlignment.LEFT);
				c.setPaddingLeft(paddingLeft);
				c.setBorder(Border.NO_BORDER);
				c.setBorderLeft(
					new SolidBorder(getDangerRatingColor(avalancheBulletin.getHighestDangerRating(), grayscale), 4));
				table.addCell(c);
			});
		}

		float[] secondColumnWidths;
		if (avalancheBulletin.isHasDaytimeDependency()) {
			secondColumnWidths = new float[]{1, 1};
			Table secondTable = new Table(secondColumnWidths).setBorder(Border.NO_BORDER);
			Paragraph am = new Paragraph(lang.getCaamlBundleString("validTimePeriod.earlier"))
				.setFont(openSansRegularFont).setFontSize(fontSizeText).setFontColor(blackColor);
			cell = new Cell(2, 1).add(am);
			cell.setBorder(Border.NO_BORDER);
			cell.setTextAlignment(TextAlignment.LEFT);
			secondTable.addHeaderCell(cell);
			ImageData regionAMImageDate = ImageDataFactory.create(getMapImage(DaytimeDependency.am, avalancheBulletin));
			Image regionAMImg = new Image(regionAMImageDate);
			regionAMImg.getAccessibilityProperties().setAlternateDescription(String.join(", ", avalancheBulletin.getPublishedRegions()));
			regionAMImg.scaleToFit(regionMapSize, regionMapSize);
			regionAMImg.setMarginRight(10);
			cell = new Cell(1, 1).add(regionAMImg);
			cell.setBorder(Border.NO_BORDER);
			cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
			secondTable.addCell(cell);
			cell = new Cell(1, 1)
					.add(createSymbols(avalancheBulletin, false));
			cell.setBorder(Border.NO_BORDER);
			secondTable.addCell(cell);
			cell = new Cell(1, 10);
			cell.add(secondTable);
			cell.setVerticalAlignment(VerticalAlignment.TOP);
			cell.setTextAlignment(TextAlignment.LEFT);
			cell.setPaddingLeft(paddingLeft);
			cell.setPaddingRight(5);
			cell.setBorder(Border.NO_BORDER);
			cell.setBorderLeft(
					new SolidBorder(getDangerRatingColor(avalancheBulletin.getHighestDangerRating(), grayscale), 4));
			table.addCell(cell);

			secondTable = new Table(secondColumnWidths).setBorder(Border.NO_BORDER);
			Paragraph pm = new Paragraph(lang.getCaamlBundleString("validTimePeriod.later"))
				.setFont(openSansRegularFont).setFontSize(fontSizeText).setFontColor(blackColor);
			cell = new Cell(2, 1).add(pm);
			cell.setBorder(Border.NO_BORDER);
			cell.setTextAlignment(TextAlignment.LEFT);
			secondTable.addHeaderCell(cell);
			ImageData regionPMImageDate = ImageDataFactory.create(getMapImage(DaytimeDependency.pm, avalancheBulletin));
			Image regionPMImg = new Image(regionPMImageDate);
			regionPMImg.getAccessibilityProperties().setAlternateDescription(String.join(", ", avalancheBulletin.getPublishedRegions()));
			regionPMImg.scaleToFit(regionMapSize, regionMapSize);
			regionPMImg.setMarginRight(10);
			cell = new Cell(1, 1).add(regionPMImg);
			cell.setBorder(Border.NO_BORDER);
			cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
			secondTable.addCell(cell);
			cell = new Cell(1, 1)
					.add(createSymbols(avalancheBulletin, true));
			cell.setBorder(Border.NO_BORDER);
			secondTable.addCell(cell);
			cell = new Cell(1, 1);
			cell.add(secondTable);
		} else {
			secondColumnWidths = new float[]{1, 1};
			Table secondTable = new Table(secondColumnWidths).setBorder(Border.NO_BORDER);
			ImageData regionImageDate = ImageDataFactory.create(getMapImage(DaytimeDependency.fd, avalancheBulletin));
			Image regionImg = new Image(regionImageDate);
			regionImg.getAccessibilityProperties().setAlternateDescription(String.join(", ", avalancheBulletin.getPublishedRegions()));
			regionImg.scaleToFit(regionMapSize, regionMapSize);
			regionImg.setMarginRight(10);
			cell = new Cell(1, 1).add(regionImg);
			cell.setBorder(Border.NO_BORDER);
			cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
			secondTable.addCell(cell);
			cell = new Cell(1, 1)
					.add(createSymbols(avalancheBulletin, false));
			cell.setBorder(Border.NO_BORDER);
			secondTable.addCell(cell);
			cell = new Cell(1, 1);
			cell.add(secondTable);
		}
		cell.setVerticalAlignment(VerticalAlignment.TOP);
		cell.setTextAlignment(TextAlignment.LEFT);
		cell.setPaddingLeft(paddingLeft);
		cell.setPaddingRight(5);
		cell.setBorder(Border.NO_BORDER);
		cell.setBorderLeft(
				new SolidBorder(getDangerRatingColor(avalancheBulletin.getHighestDangerRating(), grayscale), 4));
		if (avalancheBulletin.isHasDaytimeDependency()) {
			cell.setBorderTop(new SolidBorder(blackColor, 0.5f));
		}
		table.addCell(cell);

		// avalanche problems
		boolean hasAvalancheProblems = hasAvalancheProblems(avalancheBulletin.getForenoon())
			|| (avalancheBulletin.isHasDaytimeDependency() && hasAvalancheProblems(avalancheBulletin.getAfternoon()));
		if (hasAvalancheProblems) {
			Cell c = new Cell(1, 1);
			c.add(new Paragraph(lang.getCaamlBundleString("avalancheProblem.coreZones.label"))
				.setFont(openSansRegularFont).setFontSize(fontSizeHeadline).setFontColor(blackColor).setMarginTop(marginTopHeadline)
				.setMultipliedLeading(leadingHeadline));
			if (avalancheBulletin.isHasDaytimeDependency()) {
				c.add(new Paragraph(lang.getCaamlBundleString("validTimePeriod.earlier"))
					.setFont(openSansRegularFont).setFontSize(fontSizeText).setFontColor(blackColor).setMarginTop(5));
				c.add(createAvalancheProblems(avalancheBulletin.getForenoon()));
				c.add(new Paragraph(lang.getCaamlBundleString("validTimePeriod.later"))
					.setFont(openSansRegularFont).setFontSize(fontSizeText).setFontColor(blackColor).setMarginTop(5));
				c.add(createAvalancheProblems(avalancheBulletin.getAfternoon()));
			} else {
				c.add(createAvalancheProblems(avalancheBulletin.getForenoon()));
			}
			c.setTextAlignment(TextAlignment.LEFT);
			c.setPaddingLeft(paddingLeft);
			c.setPaddingBottom(5);
			c.setBorder(Border.NO_BORDER);
			c.setBorderLeft(
				new SolidBorder(getDangerRatingColor(avalancheBulletin.getHighestDangerRating(), grayscale), 4));
			table.addCell(c);
		}

		// avalanche activity
		avalancheBulletin.getAvActivityHighlightsIn(lang).ifPresent(text -> {
			Paragraph paragraph = new Paragraph(replaceLinebreaks(text)).setFont(openSansRegularFont)
				.setFontSize(fontSizeHighlights).setFontColor(blackColor).setMultipliedLeading(leadingHeadline);
			Cell c = new Cell(1, 1).add(paragraph);
			c.setTextAlignment(TextAlignment.LEFT);
			c.setPaddingLeft(paddingLeft);
			c.setBorder(Border.NO_BORDER);
			c.setBorderLeft(
				new SolidBorder(getDangerRatingColor(avalancheBulletin.getHighestDangerRating(), grayscale), 4));
			table.addCell(c);
		});

		avalancheBulletin.getAvActivityCommentIn(lang).ifPresent(text -> {
			Paragraph paragraph = new Paragraph(replaceLinebreaks(text)).setFont(openSansRegularFont)
				.setFontSize(fontSizeText).setFontColor(blackColor).setMultipliedLeading(leadingText)
				.setMarginBottom(5);
			Cell c = new Cell(1, 1).add(paragraph);
			c.setTextAlignment(TextAlignment.LEFT);
			c.setPaddingLeft(paddingLeft);
			c.setBorder(Border.NO_BORDER);
			c.setBorderLeft(
				new SolidBorder(getDangerRatingColor(avalancheBulletin.getHighestDangerRating(), grayscale), 4));
			table.addCell(c);
		});

		// snowpack structure and weather
		DangerPattern dangerPattern1 = avalancheBulletin.getDangerPattern1();
		DangerPattern dangerPattern2 = avalancheBulletin.getDangerPattern2();
		Optional<String> synopsisComment = avalancheBulletin.getSynopsisCommentIn(lang);
		Optional<String> snowpackStructureComment = avalancheBulletin.getSnowpackStructureCommentIn(lang);
		Optional<String> snowpackStructureHighlights = avalancheBulletin.getSnowpackStructureHighlightsIn(lang);
		Optional<String> tendencyComment = avalancheBulletin.getTendencyCommentIn(lang);
		boolean hasSnowpack = dangerPattern1 != null || dangerPattern2 != null
			|| snowpackStructureComment.isPresent()
			|| snowpackStructureHighlights.isPresent();
		if (hasSnowpack || synopsisComment.isPresent()) {

			if (hasSnowpack) {
				cell = new Cell(1, 10).add(new Paragraph(lang.getCaamlBundleString("snowpack.label"))
					.setFont(openSansRegularFont).setFontSize(fontSizeHeadline).setFontColor(blackColor).setMarginTop(5)
					.setMultipliedLeading(leadingHeadline));
				cell.setTextAlignment(TextAlignment.LEFT);
				cell.setPaddingLeft(paddingLeft);
				cell.setBorder(Border.NO_BORDER);
				cell.setBorderLeft(new SolidBorder(blue, 4));
				table.addCell(cell);

				// add danger patterns
				if (dangerPattern1 != null || dangerPattern2 != null) {
					float[] dangerPatternColumnWidths = {1, 1, 1};
					Table dangerPatternTable = new Table(dangerPatternColumnWidths);
					Paragraph dangerPatternHeadline = new Paragraph(lang.getCaamlBundleString("dangerPattern.label"))
						.setFont(openSansBoldFont).setFontSize(8).setFontColor(blackColor);
					cell = new Cell(1, 1).add(dangerPatternHeadline);
					cell.setTextAlignment(TextAlignment.LEFT);
					cell.setBorder(Border.NO_BORDER);
					dangerPatternTable.addCell(cell);

					if (dangerPattern1 != null) {
						Paragraph paragraph = new Paragraph(
							dangerPattern1.toString(lang.getLocale()))
							.setFont(openSansRegularFont).setFontSize(8).setFontColor(blackColor);
						cell = new RoundedCornersCell(1, 1).add(paragraph);
						cell.setTextAlignment(TextAlignment.LEFT);
						cell.setBorder(Border.NO_BORDER);
						// cell.setBackgroundColor(whiteColor);
						dangerPatternTable.addCell(cell);
					} else {
						cell = new Cell(1, 1).setBorder(null);
						dangerPatternTable.addCell(cell);
					}
					if (dangerPattern2 != null) {
						Paragraph paragraph = new Paragraph(
							dangerPattern2.toString(lang.getLocale()))
							.setFont(openSansRegularFont).setFontSize(8).setFontColor(blackColor);
						cell = new RoundedCornersCell(1, 1).add(paragraph);
						cell.setTextAlignment(TextAlignment.LEFT);
						cell.setBorder(Border.NO_BORDER);
						// cell.setBackgroundColor(whiteColor);
						dangerPatternTable.addCell(cell);
					} else {
						cell = new Cell(1, 1).setBorder(null);
						dangerPatternTable.addCell(cell);
					}

					cell = new Cell(1, 1).add(dangerPatternTable);
					cell.setTextAlignment(TextAlignment.LEFT);
					cell.setPaddingLeft(paddingLeft);
					cell.setBorder(Border.NO_BORDER);
					cell.setBorderLeft(new SolidBorder(blue, 4));
					table.addCell(cell);
				}

				snowpackStructureHighlights.ifPresent(text -> {
					Paragraph paragraph = new Paragraph(replaceLinebreaks(text))
						.setFont(openSansBoldFont).setFontSize(fontSizeText).setFontColor(blackColor)
						.setMultipliedLeading(leadingText);
					Cell c = new Cell(1, 1).add(paragraph);
					c.setTextAlignment(TextAlignment.LEFT);
					c.setPaddingLeft(paddingLeft);
					c.setBorder(Border.NO_BORDER);
					c.setBorderLeft(new SolidBorder(blue, 4));
					table.addCell(c);
				});

				snowpackStructureComment.ifPresent(text -> {
					Paragraph paragraph = new Paragraph(replaceLinebreaks(text))
						.setFont(openSansRegularFont).setFontSize(fontSizeText).setFontColor(blackColor)
						.setMultipliedLeading(leadingText);
					Cell c = new Cell(1, 1).add(paragraph);
					c.setTextAlignment(TextAlignment.LEFT);
					c.setPaddingLeft(paddingLeft);
					c.setBorder(Border.NO_BORDER);
					c.setBorderLeft(new SolidBorder(blue, 4));
					table.addCell(c);
				});
			}

			synopsisComment.ifPresent(text -> {
				Paragraph weatherHeadline = new Paragraph(lang.getCaamlBundleString("synopsis.label"))
					.setFont(openSansRegularFont).setFontSize(fontSizeHeadline).setFontColor(blackColor).setMarginTop(marginTopHeadline)
					.setMultipliedLeading(leadingHeadline);
				if (hasSnowpack) {
					weatherHeadline.setBorderTop(new SolidBorder(greyVeryLight, 1)).setPaddingTop(marginTopHeadline);
				}
				Cell c = new Cell(1, 1).add(weatherHeadline);
				c.setTextAlignment(TextAlignment.LEFT);
				c.setPaddingLeft(paddingLeft);
				c.setBorder(Border.NO_BORDER);
				c.setBorderLeft(new SolidBorder(blue, 4));
				table.addCell(c);

				Paragraph weatherComment = new Paragraph(replaceLinebreaks(text))
					.setFont(openSansRegularFont)
					.setFontSize(fontSizeText).setFontColor(blackColor).setMultipliedLeading(leadingText)
					.setMarginBottom(5);
				c = new Cell(1, 1).add(weatherComment);
				c.setTextAlignment(TextAlignment.LEFT);
				c.setPaddingLeft(paddingLeft);
				c.setBorder(Border.NO_BORDER);
				c.setBorderLeft(new SolidBorder(blue, 4));
				table.addCell(c);
			});
		}

		// development of avalanche danger
		if (avalancheBulletin.getTendency() != null || tendencyComment.isPresent()) {
			Paragraph developmentHeadline = new Paragraph(lang.getCaamlBundleString("tendency.progression.label"))
				.setFont(openSansRegularFont).setFontSize(fontSizeHeadline).setFontColor(blackColor).setMarginTop(marginTopHeadline)
				.setMultipliedLeading(leadingHeadline);
			if (hasSnowpack || synopsisComment.isPresent()) {
				developmentHeadline.setBorderTop(new SolidBorder(greyVeryLight, 1)).setPaddingTop(marginTopHeadline);
			}
			Cell c = new Cell(1, 1).add(developmentHeadline);
			c.add(createDevelopment(avalancheBulletin));
			tendencyComment.ifPresent(text -> c.add(new Paragraph(replaceLinebreaks(text))
				.setFont(openSansRegularFont)
				.setFontSize(fontSizeText).setFontColor(blackColor).setMultipliedLeading(leadingText)
				.setMarginBottom(5)));
			c.setTextAlignment(TextAlignment.LEFT);
			c.setPaddingLeft(paddingLeft);
			c.setBorder(Border.NO_BORDER);
			c.setBorderLeft(new SolidBorder(blue, 4));
			c.setKeepTogether(true);
			table.addCell(c);
		}

		document.add(table).setLeftMargin(50);
	}

	private Table createSymbols(AvalancheBulletin avalancheBulletin, boolean isAfternoon) {
		AvalancheBulletinDaytimeDescription daytimeBulletin;
		int height = 30;

		float[] columnWidths = { 1 };
		Table table = new Table(columnWidths).setBorder(Border.NO_BORDER);

		if (isAfternoon)
			daytimeBulletin = avalancheBulletin.getAfternoon();
		else
			daytimeBulletin = avalancheBulletin.getForenoon();

		float[] firstRowColumnWidths = { 1, 1 };
		Table firstRowTable = new Table(firstRowColumnWidths);

		Paragraph firstRow = new Paragraph("").setFont(openSansBoldFont).setFontSize(8).setFontColor(blackColor);

		Image regionImg;
		if (grayscale)
			regionImg = getImage("warning_pictos/grey/level_" + daytimeBulletin.getWarningLevelId() + ".png");
		else
			regionImg = getImage("warning_pictos/color/level_" + daytimeBulletin.getWarningLevelId() + ".png");
		if (regionImg != null) {
			regionImg.getAccessibilityProperties().setAlternateDescription(getDangerRatingText(daytimeBulletin, lang));
			regionImg.scaleToFit(70, 30);
			firstRow.add(regionImg);
		}

		Cell cell = new Cell(1, 1).add(firstRow);
		cell.setTextAlignment(TextAlignment.LEFT);
		cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
		cell.setBorder(Border.NO_BORDER);
		cell.setHeight(height);
		firstRowTable.addCell(cell);

		cell = new Cell(1, 1);
		cell.setTextAlignment(TextAlignment.LEFT);
		cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
		cell.setBorder(Border.NO_BORDER);
		cell.setHeight(height);
		cell.setPaddingRight(10);
		if (daytimeBulletin.isHasElevationDependency()) {
			if (!(isAfternoon && avalancheBulletin.getAfternoon().dangerRating(true)
					.equals(avalancheBulletin.getAfternoon().dangerRating(false)))
					&& !(!isAfternoon && avalancheBulletin.getForenoon().dangerRating(true)
							.equals(avalancheBulletin.getForenoon().dangerRating(false)))) {
				if (daytimeBulletin.getTreeline()) {
					Paragraph paragraph = new Paragraph(lang.getCaamlBundleString("elevation.treeline.capitalized"))
							.setFontColor(blackColor).setFontSize(8).setFont(openSansBoldFont);
					paragraph.setRelativePosition(-2, 2, 0, 0);
					cell.add(paragraph);
				} else if (daytimeBulletin.getElevation() > 0) {
					Paragraph paragraph = new Paragraph(daytimeBulletin.getElevation() + "m").setFontColor(blackColor)
							.setFontSize(8).setFont(openSansBoldFont);
					paragraph.setRelativePosition(-2, 2, 0, 0);
					cell.add(paragraph);
				}
			}
		}
		firstRowTable.addCell(cell);

		cell = new Cell(1, 1).add(firstRowTable);
		cell.setTextAlignment(TextAlignment.LEFT);
		cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
		cell.setBorder(Border.NO_BORDER);
		table.addCell(cell);

		return table;
	}

	private Table createDevelopment(AvalancheBulletin avalancheBulletin) {
		Table table = new Table(new float[]{1, 1, 1}).setBorder(Border.NO_BORDER).setMarginTop(5);

		int dangerRating = DangerRating.getInt(avalancheBulletin.getHighestDangerRating());
		if (dangerRating > 0) {
			Paragraph paragraph = new Paragraph().setFontColor(blackColor).setMultipliedLeading(1.0f);
			paragraph.add(new Text(String.valueOf(dangerRating)).setFont(openSansBoldFont).setFontSize(16));
			paragraph.add(new Text("\n"));
			paragraph.add(new Text(avalancheReport.getDate(lang)).setFont(openSansRegularFont).setFontSize(8));
			Cell cell = new Cell(1, 1).add(paragraph);
			cell.setTextAlignment(TextAlignment.CENTER);
			cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
			cell.setBorder(Border.NO_BORDER);
			cell.setPaddingRight(15);
			table.addCell(cell);
		}

		if (avalancheBulletin.getTendency() != null) {
			Cell cell = new Cell(1, 1);
			cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
			cell.setBorder(Border.NO_BORDER);
			Image tendencyImg = getImage(avalancheBulletin.getTendency().getSymbolPath(grayscale));
			if (tendencyImg != null) {
				tendencyImg.getAccessibilityProperties().setAlternateDescription(avalancheBulletin.getTendency().toString(lang.getLocale()));
				tendencyImg.scaleToFit(25, 20);
				cell.add(tendencyImg);
			}
			table.addCell(cell);

			Paragraph paragraph = new Paragraph().setFontSize(8).setFontColor(blackColor).setMarginLeft(5)
				.setMultipliedLeading(1.0f);
			paragraph.add(new Text(avalancheBulletin.getTendency().toString(lang.getLocale())).setFont(openSansBoldFont));
			paragraph.add(new Text("\n"));
			paragraph.add(new Text(avalancheReport.getTendencyDate(lang)).setFont(openSansRegularFont));
			cell = new Cell(1, 1).add(paragraph);
			cell.setTextAlignment(TextAlignment.LEFT);
			cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
			cell.setBorder(Border.NO_BORDER);
			table.addCell(cell);
		}

		return table;
	}

	private static boolean hasAvalancheProblems(AvalancheBulletinDaytimeDescription daytimeBulletin) {
		return daytimeBulletin != null && daytimeBulletin.getAvalancheProblems().stream()
			.anyMatch(p -> p != null && p.getAvalancheProblem() != null);
	}

	private Table createAvalancheProblems(AvalancheBulletinDaytimeDescription daytimeBulletin) {
		Table table = new Table(UnitValue.createPercentArray(new float[]{15, 9, 10, 12, 54}));
		table.setWidth(UnitValue.createPercentValue(100));
		table.setBorderCollapse(BorderCollapsePropertyValue.SEPARATE);
		table.setHorizontalBorderSpacing(0);
		table.setVerticalBorderSpacing(6);

		for (AvalancheProblem avalancheProblem : daytimeBulletin.getAvalancheProblems()) {
			if (avalancheProblem != null && avalancheProblem.getAvalancheProblem() != null) {
				createAvalancheProblem(avalancheProblem, table);
			}
		}

		return table;
	}

	private void createAvalancheProblem(AvalancheProblem avalancheProblem, Table table) {
		Cell avalancheProblemCell = getAvalancheProblemCell(avalancheProblem.getAvalancheProblem());
		avalancheProblemCell.setPaddingLeft(6);
		DangerRating dangerRating = avalancheProblem.getEawsMatrixInformation() != null
			? avalancheProblem.getEawsMatrixInformation().getDangerRating()
			: null;
		if (dangerRating != null) {
			avalancheProblemCell.setBorderLeft(new SolidBorder(getDangerRatingColor(dangerRating, grayscale), 4));
		}
		table.addCell(avalancheProblemCell.setKeepTogether(true));
		table.addCell(getAspectsCell(avalancheProblem.getAspects()));
		table.addCell(getElevationCell(avalancheProblem, table));
		if (avalancheProblem.getAvalancheType() == eu.albina.model.enumerations.AvalancheType.slab) {
			table.addCell(getMatrixInformationCell(avalancheProblem));
		} else {
			table.addCell(new Cell().setBorder(Border.NO_BORDER));
		}
	}

	private Cell getAvalancheProblemCell(eu.albina.model.enumerations.AvalancheProblem avalancheProblem) {
		if (avalancheProblem == null) {
			return new Cell().setBorder(null);
		}
		float[] avalancheProblemColumnWidths = {1};
		Table avalancheProblemTable = new Table(avalancheProblemColumnWidths).setBorder(Border.NO_BORDER);
		avalancheProblemTable.setMarginLeft(0);
		avalancheProblemTable.setMarginTop(5);
		avalancheProblemTable.setWidth(60);
		avalancheProblemTable.setHorizontalAlignment(HorizontalAlignment.CENTER);
		Image img = getImage(avalancheProblem.getSymbolPath(grayscale));
		img.getAccessibilityProperties().setAlternateDescription(avalancheProblem.toString(lang.getLocale()));
		img.scaleToFit(60, 35);

		Cell cell = new Cell(1, 1).add(img);
		cell.setBorder(Border.NO_BORDER);
		cell.setWidth(60);
		avalancheProblemTable.addCell(cell);
		Paragraph paragraph = new Paragraph(avalancheProblem.toString(lang.getLocale()))
			.setFont(openSansRegularFont).setFontSize(8).setFontColor(blackColor)
			.setMultipliedLeading(1.0f);

		cell = new Cell(1, 1).add(paragraph);
		cell.setBorder(Border.NO_BORDER);
		avalancheProblemTable.addCell(cell);

		cell = new Cell(1, 1);
		cell.setBorder(Border.NO_BORDER);
		cell.setPadding(0);
		cell.add(avalancheProblemTable);
		return cell;

	}

	private Cell getAspectsCell(Set<Aspect> aspects) {
		if (aspects == null || aspects.size() <= 0) {
			return new Cell().setBorder(null);
		}
		Image img = getImage(Aspect.getSymbolPath(aspects, grayscale));
		img.getAccessibilityProperties().setAlternateDescription(getAspectString(aspects, lang.getLocale()));
		img.scaleToFit(30, 30);
		Cell cell = new Cell(1, 1).add(img);
		cell.setBorder(Border.NO_BORDER);
		cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
		return cell;
	}

	private Cell getElevationCell(AvalancheProblem avalancheProblem, Table table) {
		int padding = 0;
		Paragraph paragraph;
		Cell cell;
		Image img;

		float[] elevationColumnWidths = { 1 };
		Table elevationTable = new Table(elevationColumnWidths);

		if (avalancheProblem.getTreelineHigh() || avalancheProblem.getElevationHigh() > 0) {
			if (avalancheProblem.getTreelineLow() || avalancheProblem.getElevationLow() > 0) {
				// elevation high and low set
				if (grayscale)
					img = getImage("elevation/grey/levels_middle_two.png");
				else
					img = getImage("elevation/color/levels_middle_two.png");
				img.getAccessibilityProperties().setAlternateDescription(getElevationString(avalancheProblem, lang));
				img.scaleToFit(70, 25);
				cell = new Cell(1, 1);
				cell.setTextAlignment(TextAlignment.LEFT);
				cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
				cell.setBorder(Border.NO_BORDER);
				cell.setPadding(padding);
				cell.add(img);
				table.addCell(cell);
				if (avalancheProblem.getTreelineHigh()) {
					Paragraph paragraph2 = new Paragraph(lang.getCaamlBundleString("elevation.treeline.capitalized"))
						.setFont(openSansBoldFont).setFontSize(8).setFontColor(blackColor);
					paragraph2.setRelativePosition(-6, 2, 0, 0);
					cell = new Cell(1, 1);
					cell.setTextAlignment(TextAlignment.LEFT);
					cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
					cell.setBorder(Border.NO_BORDER);
					cell.setPadding(padding);
					cell.add(paragraph2);
					elevationTable.addCell(cell);
				} else if (avalancheProblem.getElevationHigh() > 0) {
					Paragraph paragraph2 = new Paragraph(avalancheProblem.getElevationHigh() + "m")
						.setFont(openSansBoldFont).setFontSize(8).setFontColor(blackColor);
					paragraph2.setRelativePosition(-6, 2, 0, 0);
					cell = new Cell(1, 1);
					cell.setTextAlignment(TextAlignment.LEFT);
					cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
					cell.setBorder(Border.NO_BORDER);
					cell.setPadding(padding);
					cell.add(paragraph2);
					elevationTable.addCell(cell);
				}
				if (avalancheProblem.getTreelineLow()) {
					Paragraph paragraph2 = new Paragraph(lang.getCaamlBundleString("elevation.treeline.capitalized"))
						.setFont(openSansBoldFont).setFontSize(8).setFontColor(blackColor);
					paragraph2.setRelativePosition(-6, -3, 0, 0);
					cell = new Cell(1, 1);
					cell.setTextAlignment(TextAlignment.LEFT);
					cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
					cell.setBorder(Border.NO_BORDER);
					cell.setPadding(padding);
					cell.add(paragraph2);
					elevationTable.addCell(cell);
				} else if (avalancheProblem.getElevationLow() > 0) {
					Paragraph paragraph2 = new Paragraph(avalancheProblem.getElevationLow() + "m")
						.setFont(openSansBoldFont).setFontSize(8).setFontColor(blackColor);
					paragraph2.setRelativePosition(-6, -3, 0, 0);
					cell = new Cell(1, 1);
					cell.setTextAlignment(TextAlignment.LEFT);
					cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
					cell.setBorder(Border.NO_BORDER);
					cell.setPadding(padding);
					cell.add(paragraph2);
					elevationTable.addCell(cell);
				}
			} else {
				// elevation high set
				if (grayscale)
					img = getImage("elevation/grey/levels_below.png");
				else
					img = getImage("elevation/color/levels_below.png");
				img.getAccessibilityProperties().setAlternateDescription(getElevationString(avalancheProblem, lang));
				img.scaleToFit(70, 25);
				cell = new Cell(1, 1);
				cell.setTextAlignment(TextAlignment.LEFT);
				cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
				cell.setBorder(Border.NO_BORDER);
				cell.setPadding(padding);
				cell.add(img);
				table.addCell(cell);

				if (avalancheProblem.getTreelineHigh()) {
					paragraph = new Paragraph(lang.getCaamlBundleString("elevation.treeline.capitalized"))
						.setFont(openSansBoldFont).setFontSize(8).setFontColor(blackColor);
					paragraph.setRelativePosition(-6, -4, 0, 0);
					cell = new Cell(1, 1);
					cell.setTextAlignment(TextAlignment.LEFT);
					cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
					cell.setBorder(Border.NO_BORDER);
					cell.add(paragraph);
					elevationTable.addCell(cell);
				} else if (avalancheProblem.getElevationHigh() > 0) {
					paragraph = new Paragraph(avalancheProblem.getElevationHigh() + "m").setFont(openSansBoldFont)
						.setFontSize(8).setFontColor(blackColor);
					paragraph.setRelativePosition(-6, -4, 0, 0);
					cell = new Cell(1, 1);
					cell.setTextAlignment(TextAlignment.LEFT);
					cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
					cell.setBorder(Border.NO_BORDER);
					cell.add(paragraph);
					elevationTable.addCell(cell);
				}
			}
		} else if (avalancheProblem.getTreelineLow() || avalancheProblem.getElevationLow() > 0) {
			// elevation low set
			if (grayscale)
				img = getImage("elevation/grey/levels_above.png");
			else
				img = getImage("elevation/color/levels_above.png");
			img.getAccessibilityProperties().setAlternateDescription(getElevationString(avalancheProblem, lang));
			img.scaleToFit(70, 25);
			img.setMarginLeft(5);
			cell = new Cell(1, 1);
			cell.setTextAlignment(TextAlignment.LEFT);
			cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
			cell.setBorder(Border.NO_BORDER);
			cell.setPadding(padding);
			cell.add(img);
			table.addCell(cell);

			if (avalancheProblem.getTreelineLow()) {
				paragraph = new Paragraph(lang.getCaamlBundleString("elevation.treeline.capitalized"))
					.setFont(openSansBoldFont).setFontSize(8).setFontColor(blackColor);
				paragraph.setRelativePosition(-6, 4, 0, 0);
				cell = new Cell(1, 1);
				cell.setTextAlignment(TextAlignment.LEFT);
				cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
				cell.setBorder(Border.NO_BORDER);
				cell.add(paragraph);
				elevationTable.addCell(cell);
			} else if (avalancheProblem.getElevationLow() > 0) {
				paragraph = new Paragraph(avalancheProblem.getElevationLow() + "m").setFont(openSansBoldFont)
					.setFontSize(8).setFontColor(blackColor);
				paragraph.setRelativePosition(-6, 4, 0, 0);
				cell = new Cell(1, 1);
				cell.setTextAlignment(TextAlignment.LEFT);
				cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
				cell.setBorder(Border.NO_BORDER);
				cell.add(paragraph);
				elevationTable.addCell(cell);
			}
		} else {
			// no elevation set
			if (grayscale)
				img = getImage("elevation/grey/levels_all.png");
			else
				img = getImage("elevation/color/levels_all.png");
			img.getAccessibilityProperties().setAlternateDescription(getElevationString(avalancheProblem, lang));
			img.scaleToFit(70, 25);
			img.setMarginLeft(5);
			cell = new Cell(1, 1);
			cell.setTextAlignment(TextAlignment.LEFT);
			cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
			cell.setBorder(Border.NO_BORDER);
			cell.setPadding(padding);
			cell.add(img);
			table.addCell(cell);
		}
		cell = new Cell(1, 1);
		cell.setTextAlignment(TextAlignment.LEFT);
		cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
		cell.setBorder(Border.NO_BORDER);
		cell.add(elevationTable);
		cell.setPadding(0);
		return cell;
	}

	private Cell getMatrixInformationCell(AvalancheProblem avalancheProblem) {
		if (avalancheProblem.getEawsMatrixInformation() == null) {
			return new Cell().setBorder(null);
		}
		Paragraph paragraph = new Paragraph().setFont(openSansRegularFont).setFontSize(8).setFontColor(blackColor);
		paragraph.add(new Text(avalancheProblem.getAvalancheType().toString(lang.getLocale()) + "\n")
			.setFont(openSansBoldFont));
		avalancheProblem.getMatrixParameters(lang).forEach((label, value) -> {
			paragraph.add(new Text(label + ": "));
			paragraph.add(new Text(value + "\n").setFontColor(getColor(avalancheReport.getRegion().getPdfColor())));
		});
		Cell cell = new Cell(1, 1);
		cell.setTextAlignment(TextAlignment.LEFT);
		cell.setVerticalAlignment(VerticalAlignment.MIDDLE);
		cell.setBorder(Border.NO_BORDER);
		cell.setPadding(0);
		cell.add(paragraph);
		return cell;
	}

	private final Map<String, Image> imageMap = new HashMap<>();

	public Image getImage(String name) {
		return imageMap.computeIfAbsent(name, resourceName -> {
			URL resource = Resources.getResource("images/" + resourceName);
			ImageData imageData = ImageDataFactory.create(resource);
			return new Image(imageData);
		});
	}

	private Color getDangerRatingColor(DangerRating dangerRating, boolean grayscale) {
		if (grayscale) {
			return switch (dangerRating) {
				case low -> dangerLevel1ColorBw;
				case moderate -> dangerLevel2ColorBw;
				case considerable -> dangerLevel3ColorBw;
				case high -> dangerLevel4ColorBw;
				case very_high -> dangerLevel5ColorRedBw;
				default -> whiteColor;
			};
		} else {
			return switch (dangerRating) {
				case low -> dangerLevel1Color;
				case moderate -> dangerLevel2Color;
				case considerable -> dangerLevel3Color;
				case high -> dangerLevel4Color;
				case very_high -> dangerLevel5ColorRed;
				default -> whiteColor;
			};
		}
	}

	private Color getDangerRatingBackgroundColor(DangerRating dangerRating, boolean grayscale) {
		if (grayscale) {
			return switch (dangerRating) {
				case low -> dangerLevel1ColorBw;
				case moderate -> dangerLevel2ColorBw;
				case considerable -> whiteColor;
				case high -> whiteColor;
				case very_high -> whiteColor;
				default -> whiteColor;
			};
		} else {
			return switch (dangerRating) {
				case low -> dangerLevel1Color;
				case moderate -> dangerLevel2Color;
				case considerable -> whiteColor;
				case high -> whiteColor;
				case very_high -> whiteColor;
				default -> whiteColor;
			};
		}
	}

	private Color getDangerRatingTextColor(DangerRating dangerRating, boolean grayscale) {
		if (grayscale) {
			return switch (dangerRating) {
				case low -> blackColor;
				case moderate -> blackColor;
				case considerable -> dangerLevel3ColorBw;
				case high -> dangerLevel4ColorBw;
				case very_high -> dangerLevel5ColorRedBw;
				default -> blackColor;
			};
		} else {
            return switch (dangerRating) {
                case low -> blackColor;
                case moderate -> blackColor;
                case considerable -> dangerLevel3Color;
                case high -> dangerLevel4Color;
                case very_high -> dangerLevel5ColorRed;
                default -> blackColor;
            };
		}
	}

	/**
	 * Front page of the compact layout, laid out top-down: general headline, overview map(s) (forenoon and afternoon
	 * side by side), legend and an overview of all bulletins.
	 */
	private void createCompactFrontPage(Document document) throws MalformedURLException {
		avalancheReport.getGeneralHeadline(lang).ifPresent(text -> document.add(new Paragraph(text)
			.setFont(openSansBoldFont).setFontSize(14).setFontColor(blackColor)
			.setMultipliedLeading(1.1f).setMarginTop(0).setMarginBottom(10)));

		if (avalancheReport.hasDaytimeDependency()) {
			Table maps = new Table(2).useAllAvailableWidth().setBorder(Border.NO_BORDER);
			for (DaytimeDependency daytimeDependency : List.of(DaytimeDependency.am, DaytimeDependency.pm)) {
				String label = getDaytimeLabel(daytimeDependency);
				Image map = new Image(ImageDataFactory.create(getMapImage(daytimeDependency))).setAutoScaleWidth(true);
				map.getAccessibilityProperties().setAlternateDescription(lang.getCaamlBundleString("forecast.label") + " " + label);
				maps.addCell(new Cell().setBorder(Border.NO_BORDER).setPadding(0)
					.setPaddingLeft(daytimeDependency == DaytimeDependency.am ? 0 : 5)
					.setPaddingRight(daytimeDependency == DaytimeDependency.am ? 5 : 0)
					.add(new Paragraph(label).setFont(openSansBoldFont).setFontSize(12).setFontColor(blackColor).setMargin(0).setMarginBottom(3))
					.add(map));
			}
			document.add(maps);
		} else {
			Image map = new Image(ImageDataFactory.create(getMapImage(DaytimeDependency.fd)))
				.setWidth(UnitValue.createPercentValue(75)).setHorizontalAlignment(HorizontalAlignment.CENTER);
			map.getAccessibilityProperties().setAlternateDescription(lang.getCaamlBundleString("forecast.label"));
			document.add(map);
		}

		// the legend is drawn on the canvas, reserve its space in the document flow
		LayoutArea area = document.getRenderer().getCurrentArea();
		PdfPage page = document.getPdfDocument().getPage(area.getPageNumber());
		PdfCanvas pdfCanvas = new PdfCanvas(page.newContentStreamAfter(), page.getResources(), document.getPdfDocument());
		drawLegend(pdfCanvas, page.getPageSize(), (int) area.getBBox().getTop() - 25);
		pdfCanvas.release();
		document.add(new Div().setHeight(70));

		document.add(createBulletinOverview());
	}

	private void createPdfFrontPage(PdfDocument pdf) throws MalformedURLException {
		PdfPage page = pdf.addNewPage();
		Rectangle pageSize = page.getPageSize();
		PdfCanvas pdfCanvas = new PdfCanvas(page.newContentStreamBefore(), page.getResources(), pdf);
		Canvas canvas = new Canvas(pdfCanvas, page.getPageSize());

		int mapY;
		int mapWidth;
		int mapHeight;
		Region region = avalancheReport.getRegion();

		// Add overview maps
		if (avalancheReport.hasDaytimeDependency()) {
			mapY = region.getPdfMapYAmPm();
			mapWidth = region.getPdfMapWidthAmPm();
			mapHeight = region.getPdfMapHeight();

			avalancheReport.getGeneralHeadline(lang).ifPresent(text -> {
				Text title = new Text(text)
					.setFont(openSansBoldFont)
					.setFontSize(14)
					.setFontColor(blackColor);
				Paragraph p = new Paragraph().add(title)
					.setMultipliedLeading(1.1f)
					.setFixedPosition(pageSize.getWidth() / 2f - 260, mapY + 2 * mapHeight * 0.88f + 80, mapWidth);
				canvas.add(p);
			});

			ImageData overviewMapAMImageData = ImageDataFactory.create(getMapImage(DaytimeDependency.am));
			Image overviewMapAMImg = new Image(overviewMapAMImageData);
			overviewMapAMImg.getAccessibilityProperties().setAlternateDescription(lang.getCaamlBundleString("forecast.label"));
			overviewMapAMImg.scaleToFit(mapWidth, 500);
			overviewMapAMImg.setFixedPosition(pageSize.getWidth() / 2f - mapWidth / 2f, mapY + mapHeight + 40);
			canvas.add(overviewMapAMImg);
			pdfCanvas.beginText().setFontAndSize(openSansBoldFont, 14)
					.moveText(pageSize.getWidth() / 2f - 240, mapY + mapHeight * 2 + 50).setColor(blackColor, true)
					.showText(lang.getCaamlBundleString("validTimePeriod.earlier")).endText();

			ImageData overviewMapPMImageData = ImageDataFactory.create(getMapImage(DaytimeDependency.pm));
			Image overviewMapPMImg = new Image(overviewMapPMImageData);
			overviewMapAMImg.getAccessibilityProperties().setAlternateDescription(lang.getCaamlBundleString("forecast.label"));
			overviewMapPMImg.scaleToFit(mapWidth, 500);
			overviewMapPMImg.setFixedPosition(pageSize.getWidth() / 2f - mapWidth / 2f, mapY);
			canvas.add(overviewMapPMImg);
			pdfCanvas.beginText().setFontAndSize(openSansBoldFont, 14)
					.moveText(pageSize.getWidth() / 2f - 240, mapY + mapHeight + 10).setColor(blackColor, true)
					.showText(lang.getCaamlBundleString("validTimePeriod.later")).endText();
		} else {
			ImageData overviewMapImageData = ImageDataFactory.create(getMapImage(DaytimeDependency.fd));
			Image overviewMapImg = new Image(overviewMapImageData);
			overviewMapImg.getAccessibilityProperties().setAlternateDescription(lang.getCaamlBundleString("forecast.label"));
			mapY = region.getPdfMapYFd();

			avalancheReport.getGeneralHeadline(lang).ifPresent(text -> {
				Text title = new Text(text)
					.setFont(openSansBoldFont)
					.setFontSize(14)
					.setFontColor(blackColor);
				Paragraph p = new Paragraph().add(title)
					.setMultipliedLeading(1.1f)
 					.setFixedPosition(pageSize.getWidth() / 2f - region.getPdfMapWidthFd() / 2f, region.getPdfMapYFd() + region.getPdfMapHeight() + 120, region.getPdfMapWidthFd());
				canvas.add(p);
			});

			overviewMapImg.scaleToFit(region.getPdfMapWidthFd(), 500);
			overviewMapImg.setFixedPosition(pageSize.getWidth() / 2f - region.getPdfMapWidthFd() / 2f, mapY);
			canvas.add(overviewMapImg);
		}

		drawLegend(pdfCanvas, pageSize, mapY - 40);

		canvas.close();
		pdfCanvas.release();
	}

	private void drawLegend(PdfCanvas pdfCanvas, Rectangle pageSize, int legendY) {
		int legendEntryWidth = 50;
		int legendEntryHeight = 8;

		if (grayscale) {
			Rectangle dangerLevel1Rectangle = new Rectangle(
					pageSize.getWidth() / 2f - 2 * legendEntryWidth - legendEntryWidth / 2f, legendY, legendEntryWidth,
					legendEntryHeight);
			pdfCanvas.rectangle(dangerLevel1Rectangle).setColor(dangerLevel1ColorBw, true).fill();
			Rectangle dangerLevel2Rectangle = new Rectangle(
					pageSize.getWidth() / 2f - legendEntryWidth - legendEntryWidth / 2f, legendY, legendEntryWidth,
					legendEntryHeight);
			pdfCanvas.rectangle(dangerLevel2Rectangle).setColor(dangerLevel2ColorBw, true).fill();
			Rectangle dangerLevel3Rectangle = new Rectangle(pageSize.getWidth() / 2f - legendEntryWidth / 2f, legendY,
					legendEntryWidth, legendEntryHeight);
			pdfCanvas.rectangle(dangerLevel3Rectangle).setColor(dangerLevel3ColorBw, true).fill();
			Rectangle dangerLevel4Rectangle = new Rectangle(pageSize.getWidth() / 2f + legendEntryWidth / 2f, legendY,
					legendEntryWidth, legendEntryHeight);
			pdfCanvas.rectangle(dangerLevel4Rectangle).setColor(dangerLevel4ColorBw, true).fill();

			for (int j = 0; j < 2; j++) {
				for (int i = 0; i < 12; i++) {
					Rectangle dangerLevel5Rectangle = new Rectangle(
							pageSize.getWidth() / 2f + legendEntryWidth + legendEntryWidth / 2f + i * 4, legendY + j * 4,
							4, 4);
					if ((i + j) % 2 == 0)
						pdfCanvas.rectangle(dangerLevel5Rectangle).setColor(dangerLevel5ColorRedBw, true).fill();
					else
						pdfCanvas.rectangle(dangerLevel5Rectangle).setColor(dangerLevel5ColorBlackBw, true).fill();
				}
			}
		} else {
			Rectangle dangerLevel1Rectangle = new Rectangle(
					pageSize.getWidth() / 2f - 2 * legendEntryWidth - legendEntryWidth / 2f, legendY, legendEntryWidth,
					legendEntryHeight);
			pdfCanvas.rectangle(dangerLevel1Rectangle).setColor(dangerLevel1Color, true).fill();
			Rectangle dangerLevel2Rectangle = new Rectangle(
					pageSize.getWidth() / 2f - legendEntryWidth - legendEntryWidth / 2f, legendY, legendEntryWidth,
					legendEntryHeight);
			pdfCanvas.rectangle(dangerLevel2Rectangle).setColor(dangerLevel2Color, true).fill();
			Rectangle dangerLevel3Rectangle = new Rectangle(pageSize.getWidth() / 2f - legendEntryWidth / 2f, legendY,
					legendEntryWidth, legendEntryHeight);
			pdfCanvas.rectangle(dangerLevel3Rectangle).setColor(dangerLevel3Color, true).fill();
			Rectangle dangerLevel4Rectangle = new Rectangle(pageSize.getWidth() / 2f + legendEntryWidth / 2f, legendY,
					legendEntryWidth, legendEntryHeight);
			pdfCanvas.rectangle(dangerLevel4Rectangle).setColor(dangerLevel4Color, true).fill();

			for (int j = 0; j < 2; j++) {
				for (int i = 0; i < 12; i++) {
					Rectangle dangerLevel5Rectangle = new Rectangle(
							pageSize.getWidth() / 2f + legendEntryWidth + legendEntryWidth / 2f + i * 4, legendY + j * 4,
							4, 4);
					if ((i + j) % 2 == 0)
						pdfCanvas.rectangle(dangerLevel5Rectangle).setColor(dangerLevel5ColorRed, true).fill();
					else
						pdfCanvas.rectangle(dangerLevel5Rectangle).setColor(dangerLevel5ColorBlack, true).fill();
				}
			}
		}

		float width;
		float fontSize = 8;
		int y = legendY - 10;
		width = openSansBoldFont.getContentWidth(new PdfString("1")) * 0.001f * fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansBoldFont, fontSize)
				.moveText(pageSize.getWidth() / 2f - 2 * legendEntryWidth - width, y).setColor(blackColor, true)
				.showText("1").endText();
		width = openSansBoldFont.getContentWidth(new PdfString("2")) * 0.001f * fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansBoldFont, fontSize)
				.moveText(pageSize.getWidth() / 2f - legendEntryWidth - width, y).setColor(blackColor, true)
				.showText("2").endText();
		width = openSansBoldFont.getContentWidth(new PdfString("3")) * 0.001f * fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansBoldFont, fontSize).moveText(pageSize.getWidth() / 2f - width, y)
				.setColor(blackColor, true).showText("3").endText();
		width = openSansBoldFont.getContentWidth(new PdfString("4")) * 0.001f * fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansBoldFont, fontSize)
				.moveText(pageSize.getWidth() / 2f + legendEntryWidth - width, y).setColor(blackColor, true)
				.showText("4").endText();
		width = openSansBoldFont.getContentWidth(new PdfString("5")) * 0.001f * fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansBoldFont, fontSize)
				.moveText(pageSize.getWidth() / 2f + 2 * legendEntryWidth - width, y).setColor(blackColor, true)
				.showText("5").endText();

		y = y - 9;
		width = openSansRegularFont.getContentWidth(new PdfString(DangerRating.low.toString(lang.getLocale(), false)))
				* 0.001f * fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansRegularFont, fontSize)
				.moveText(pageSize.getWidth() / 2f - 2 * legendEntryWidth - width, y).setColor(blackColor, true)
				.showText(DangerRating.low.toString(lang.getLocale(), false)).endText();
		width = openSansRegularFont
				.getContentWidth(new PdfString(DangerRating.moderate.toString(lang.getLocale(), false))) * 0.001f
				* fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansRegularFont, fontSize)
				.moveText(pageSize.getWidth() / 2f - legendEntryWidth - width, y).setColor(blackColor, true)
				.showText(DangerRating.moderate.toString(lang.getLocale(), false)).endText();
		width = openSansRegularFont
				.getContentWidth(new PdfString(DangerRating.considerable.toString(lang.getLocale(), false))) * 0.001f
				* fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansRegularFont, fontSize).moveText(pageSize.getWidth() / 2f - width, y)
				.setColor(blackColor, true).showText(DangerRating.considerable.toString(lang.getLocale(), false))
				.endText();
		width = openSansRegularFont.getContentWidth(new PdfString(DangerRating.high.toString(lang.getLocale(), false)))
				* 0.001f * fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansRegularFont, fontSize)
				.moveText(pageSize.getWidth() / 2f + legendEntryWidth - width, y).setColor(blackColor, true)
				.showText(DangerRating.high.toString(lang.getLocale(), false)).endText();
		width = openSansRegularFont
				.getContentWidth(new PdfString(DangerRating.very_high.toString(lang.getLocale(), false))) * 0.001f
				* fontSize / 2f;
		pdfCanvas.beginText().setFontAndSize(openSansRegularFont, fontSize)
				.moveText(pageSize.getWidth() / 2f + 2 * legendEntryWidth - width, y).setColor(blackColor, true)
				.showText(DangerRating.very_high.toString(lang.getLocale(), false)).endText();
	}

	protected String getMapImage(DaytimeDependency daytimeDependency, AvalancheBulletin avalancheBulletin) throws MalformedURLException {
		String filename = MapUtil.filename(avalancheReport.getRegion(), avalancheBulletin, daytimeDependency, grayscale, MapImageFormat.jpg);
		return getMapImage(filename);
	}

	protected String getMapImage(DaytimeDependency daytimeDependency) throws MalformedURLException {
		String filename = MapUtil.getOverviewMapFilename(avalancheReport.getRegion(), daytimeDependency, grayscale);
		return getMapImage(filename);
	}

	protected String getMapImage(String filename) {
		Path local = avalancheReport.getMapsPathForPDF().resolve(filename);
		if (Files.exists(local)) {
			return local.toString();
		}
		String url = avalancheReport.getMapsUrl() + "/" + filename;
		logger.debug("Local map {} not found, fetching map from {}", local, url);
		return url;
	}

	private String replaceLinebreaks(String text) {
		return text.replaceAll("[ ]*<br\\/>[ ]*", "\n");
	}

	public static String getDangerRatingText(AvalancheBulletinDaytimeDescription daytimeBulletin, LanguageCode lang) {
		String dangerRatingBelow;
		String dangerRatingAbove;
		if (daytimeBulletin.dangerRating(false) == null || daytimeBulletin.dangerRating(false).equals(DangerRating.missing) || daytimeBulletin.dangerRating(false).equals(DangerRating.no_rating) || daytimeBulletin.dangerRating(false).equals(DangerRating.no_snow)) {
			dangerRatingBelow = DangerRating.no_rating.toString(lang.getLocale(), true);
		} else {
			dangerRatingBelow = daytimeBulletin.dangerRating(false).toString(lang.getLocale(), true);
		}
		if (daytimeBulletin.dangerRating(true) == null || daytimeBulletin.dangerRating(true).equals(DangerRating.missing) || daytimeBulletin.dangerRating(true).equals(DangerRating.no_rating) || daytimeBulletin.dangerRating(true).equals(DangerRating.no_snow)) {
			dangerRatingAbove = DangerRating.no_rating.toString(lang.getLocale(), true);
		} else {
			dangerRatingAbove = daytimeBulletin.dangerRating(true).toString(lang.getLocale(), true);
		}

		if (daytimeBulletin.getTreeline()) {
			return MessageFormat.format(lang.getBundleString("danger-rating.elevation"), dangerRatingBelow, lang.getCaamlBundleString("elevation.treeline"), dangerRatingAbove, lang.getCaamlBundleString("elevation.treeline"));
		} else if (daytimeBulletin.getElevation() > 0) {
			String elevation = daytimeBulletin.getElevation() + lang.getBundleString("unit.meter");
			return MessageFormat.format(lang.getBundleString("danger-rating.elevation"), dangerRatingBelow, elevation, dangerRatingAbove, elevation);
		} else {
			return dangerRatingAbove;
		}
	}

	public static String getElevationString(AvalancheProblem avalancheProblem, LanguageCode lang) {
		if (avalancheProblem.getTreelineHigh() || avalancheProblem.getElevationHigh() > 0) {
			if (avalancheProblem.getTreelineLow() || avalancheProblem.getElevationLow() > 0) {
				// elevation high and low set
				String low = "";
				String high = "";
				if (avalancheProblem.getTreelineLow()) {
					// elevation low treeline
					low = lang.getCaamlBundleString("elevation.treeline");
				} else if (avalancheProblem.getElevationLow() > 0) {
					// elevation low number
					low = avalancheProblem.getElevationLow() + lang.getBundleString("unit.meter");
				}
				if (avalancheProblem.getTreelineHigh()) {
					// elevation high treeline
					high = lang.getCaamlBundleString("elevation.treeline");
				} else if (avalancheProblem.getElevationHigh() > 0) {
					// elevation high number
					high = avalancheProblem.getElevationHigh() + lang.getBundleString("unit.meter");
				}
				return MessageFormat.format(lang.getCaamlBundleString("elevation.band"), low, high);
			} else {
				// elevation high set
				String high = "";
				if (avalancheProblem.getTreelineHigh()) {
					// elevation high treeline
					high = lang.getCaamlBundleString("elevation.treeline");
				} else if (avalancheProblem.getElevationHigh() > 0) {
					// elevation high number
					high = avalancheProblem.getElevationHigh() + lang.getBundleString("unit.meter");
				}
				return MessageFormat.format(lang.getCaamlBundleString("elevation.below"), high);
			}
		} else if (avalancheProblem.getTreelineLow() || avalancheProblem.getElevationLow() > 0) {
			// elevation low set
			String low = "";
			if (avalancheProblem.getTreelineLow()) {
				// elevation low treeline
				low = lang.getCaamlBundleString("elevation.treeline");
			} else if (avalancheProblem.getElevationLow() > 0) {
				// elevation low number
				low = avalancheProblem.getElevationLow() + lang.getBundleString("unit.meter");
			}
			return MessageFormat.format(lang.getCaamlBundleString("elevation.above"), low);
		} else {
			// no elevation set
			return lang.getCaamlBundleString("elevation.all");
		}
	}

	public static String getAspectString(Set<Aspect> aspects, Locale locale) {
		StringJoiner aspectString = new StringJoiner(", ");
		for (Aspect aspect : aspects) {
			aspectString.add(aspect.toString(locale));
		}
		return aspectString.toString();
	}
}
