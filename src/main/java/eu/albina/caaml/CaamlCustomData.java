// SPDX-License-Identifier: AGPL-3.0-or-later
package eu.albina.caaml;

/**
 * Optional custom data to include in CAAML bulletins.
 */
public enum CaamlCustomData {
	/**
	 * Danger level subdivision ({@code minus}, {@code neutral}, {@code plus}) as {@code dangerRatings[].customData.CH.subdivision}, following the SLF format.
	 */
	SLF_SUBDIVISION
}
