// SPDX-License-Identifier: AGPL-3.0-or-later
package eu.albina.caaml;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import eu.albina.model.AvalancheReport;

import eu.albina.model.enumerations.LanguageCode;
import jakarta.inject.Singleton;

/**
 * CAAML (Canadian Avalanche Association Markup Language) is a standard for the electronic representation
 * of information pertinent to avalanche safety operations.
 *
 * @see <a href="http://caaml.org/">caaml.org</a>
 * @see <a href="https://gitlab.com/albina-euregio/albina-caaml">gitlab.com/albina-euregio/albina-caaml</a>
 */
@Singleton
public class Caaml {

	public void createCaamlFiles(AvalancheReport avalancheReport, List<AvalancheReport> previousReports) throws IOException {
		Path dirPath = avalancheReport.getPdfDirectory();
		Files.createDirectories(dirPath);

		for (LanguageCode lang : avalancheReport.getRegion().getEnabledLanguages()) {
			Caaml6 caaml6 = new Caaml6(avalancheReport, previousReports, lang);
			Path pathJSON = dirPath.resolve("%s_%s_%s_CAAMLv6.json".formatted(avalancheReport.getValidityDateString(), avalancheReport.getRegion().getId(), lang));
			Files.writeString(pathJSON, caaml6.createJSON(), StandardCharsets.UTF_8);
			Path pathXML = dirPath.resolve("%s_%s_%s_CAAMLv6.xml".formatted(avalancheReport.getValidityDateString(), avalancheReport.getRegion().getId(), lang));
			Files.writeString(pathXML, caaml6.createXML(), StandardCharsets.UTF_8);
		}
	}

	public String createCaaml(AvalancheReport avalancheReport, List<AvalancheReport> previousReports, LanguageCode lang, CaamlVersion version) {
		return createCaaml(avalancheReport, previousReports, lang, version, Set.of());
	}

	public String createCaaml(AvalancheReport avalancheReport, List<AvalancheReport> previousReports, LanguageCode lang, CaamlVersion version, Set<CaamlCustomData> customData) {
		Caaml6 caaml6 = new Caaml6(avalancheReport, previousReports, lang, customData);
		if (version == CaamlVersion.V6_JSON) {
			return caaml6.createJSON();
		} else {
			return caaml6.createXML();
		}
	}

}
