// SPDX-License-Identifier: AGPL-3.0-or-later
package eu.albina.caaml;

/**
 * Optional custom data to include in CAAML bulletins.
 */
public enum CaamlCustomData {
	/**
	 * Danger level subdivision as {@code avalancheProblems[].customData.CH.subdivision},
	 * copied 1:1 from {@link eu.albina.model.enumerations.DangerRatingModificator} ({@code none}, {@code minus}, {@code equal}, {@code plus}).
	 */
	SUBDIVISION
}
