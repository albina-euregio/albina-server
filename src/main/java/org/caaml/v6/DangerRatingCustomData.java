// SPDX-License-Identifier: AGPL-3.0-or-later
package org.caaml.v6;

import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import io.micronaut.serde.annotation.Serdeable;

/**
 * Custom data for danger ratings, following the SLF format.
 */
@Serdeable
public record DangerRatingCustomData(
	@JacksonXmlProperty(localName = "CH")
	CH CH
) {

	/**
	 * @param subdivision danger level subdivision: {@code minus}, {@code neutral}, {@code plus}
	 */
	@Serdeable
	public record CH(
		String subdivision
	) {
	}
}
