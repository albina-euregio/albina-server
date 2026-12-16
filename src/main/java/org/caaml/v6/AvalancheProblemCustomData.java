// SPDX-License-Identifier: AGPL-3.0-or-later
package org.caaml.v6;

import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record AvalancheProblemCustomData(
	@JacksonXmlProperty(localName = "ALBINA")
	ALBINA ALBINA,
	@JacksonXmlProperty(localName = "CH")
	CH CH
) {


	@Serdeable
	public record ALBINA(
		@JacksonXmlElementWrapper(useWrapping = false) @JacksonXmlProperty(localName = "avalancheType")
		String avalancheType
	) {
	}

	/**
	 * @param subdivision danger level subdivision, copied from {@link eu.albina.model.enumerations.DangerRatingModificator}: {@code none}, {@code minus}, {@code equal}, {@code plus}
	 */
	@Serdeable
	public record CH(
		String subdivision
	) {
	}
}
