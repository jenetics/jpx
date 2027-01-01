/*
 * Java GPX Library (@__identifier__@).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.jenetics.jpx.format;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertThrows;
import static io.jenetics.jpx.format.LocationFormatter.ISO_LAT_LONG;
import static io.jenetics.jpx.format.LocationFormatter.ISO_LAT_MEDIUM;
import static io.jenetics.jpx.format.LocationFormatter.ISO_LAT_SHORT;
import static io.jenetics.jpx.format.LocationFormatter.ISO_LONG;
import static io.jenetics.jpx.format.LocationFormatter.ISO_LON_LONG;
import static io.jenetics.jpx.format.LocationFormatter.ISO_LON_MEDIUM;
import static io.jenetics.jpx.format.LocationFormatter.ISO_LON_SHORT;
import static io.jenetics.jpx.format.LocationFormatter.ISO_MEDIUM;
import static io.jenetics.jpx.format.LocationFormatter.ISO_SHORT;
import static io.jenetics.jpx.format.LocationFormatter.ofPattern;

import java.text.ParsePosition;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.jpx.Latitude;
import io.jenetics.jpx.Longitude;

public class LocationFormatterRegressionTest extends Fixture {

	@Test(dataProvider = "roundTrips")
	public void roundTrip(
		final LocationFormatter formatter,
		final Location location,
		final String expected,
		final Location parsed
	) {
		assertEquals(formatter.format(location), expected);
		assertEquals(formatter.parse(expected), parsed);
		final var reconstructed = ofPattern(formatter.toPattern());
		assertEquals(reconstructed.format(location), expected);
		assertEquals(reconstructed.parse(expected), parsed);
	}

	@DataProvider
	public Object[][] roundTrips() {
		return new Object[][] {
			{ISO_LAT_MEDIUM, latitude(-0.5), "-0030.000", latitude(-0.5)},
			{ISO_LAT_LONG, latitude(-0.5), "-003000.00", latitude(-0.5)},
			{ISO_LON_MEDIUM, longitude(-0.5), "-00030.000", longitude(-0.5)},
			{ISO_LON_LONG, longitude(-0.5), "-0003000.00", longitude(-0.5)},
			{ISO_LAT_LONG, latitude(-0.0), "-000000.00", latitude(-0.0)},
			{ISO_LAT_MEDIUM, latitude(12.999999999), "+1300.000", latitude(13)},
			{ISO_LAT_LONG, latitude(12.999999999), "+130000.00", latitude(13)},
			{ISO_LON_MEDIUM, longitude(-179.999999999), "-18000.000", longitude(-180)},
			{ISO_LON_LONG, longitude(-179.999999999), "-1800000.00", longitude(-180)},
			{ISO_LAT_LONG, latitude(89.999999999), "+900000.00", latitude(90)},
			{ISO_LAT_LONG, latitude(12 + 59.999999/3600), "+120100.00", latitude(12 + 1.0/60)},
			{ofPattern("D[ MM]"), latitude(12.75), "12 45", latitude(12.75)},
			{ofPattern("[D MM]"), latitude(12.75), "12 45", latitude(12.75)},
			{ofPattern("[DX]"), latitude(-12), "12S", latitude(-12)},
			{ofPattern("d[ mm]"), longitude(12.75), "12 45", longitude(12.75)},
			{ofPattern("[dx]"), longitude(-12), "12W", longitude(-12)},
			{ofPattern("D'pre''post'"), latitude(12), "12pre'post", latitude(12)},
			{ofPattern("D'pre''''post'"), latitude(12), "12pre''post", latitude(12)},
			{ofPattern("D'X'"), latitude(12), "12X", latitude(12)},
			{ofPattern("D'[+X]'"), latitude(12), "12[+X]", latitude(12)},
			{ofPattern("D'D''D'"), latitude(12), "12D'D", latitude(12)},
			{ofPattern("D'aD''D'"), latitude(12), "12aD'D", latitude(12)},
			{ofPattern("D'D''''D'"), latitude(12), "12D''D", latitude(12)},
			{ofPattern("D['D''D']"), latitude(12), "12D'D", latitude(12)},
			{ofPattern("D'D'''"), latitude(12), "12D'", latitude(12)},
			{ofPattern("D'''D'"), latitude(12), "12'D", latitude(12)}
		};
	}

	@Test(dataProvider = "absentOptionals")
	public void absentOptional(final String pattern) {
		assertEquals(ofPattern(pattern).parse("12"), latitude(12));
	}

	@DataProvider
	public Object[] absentOptionals() {
		return new String[] {"D[ MM]", "D[X]", "D[ MM'!']"};
	}

	@Test
	public void optionalRollback() {
		final var pos = new ParsePosition(0);
		final var parsed = ofPattern("D[ MM'!']").parse("12 34", pos);
		assertEquals(parsed, latitude(12));
		assertEquals(pos.getIndex(), 2);
		assertEquals(pos.getErrorIndex(), -1);
	}

	@Test(dataProvider = "invalidInputs")
	public void invalidInput(final String pattern, final String input) {
		assertThrows(ParseException.class, () -> ofPattern(pattern).parse(input));
	}

	@DataProvider
	public Object[][] invalidInputs() {
		return new Object[][] {
			{"+E'CRS'", "+100"}, {"+E'CRS'", "+100CR"},
			{ISO_SHORT.toPattern(), "+12.34+056.78+100"},
			{ISO_LAT_SHORT.toPattern(), "+1.23"},
			{ISO_LAT_SHORT.toPattern(), "+1.234"},
			{ISO_LAT_SHORT.toPattern(), "+12.3x"},
			{ISO_LAT_SHORT.toPattern(), "+12345"},
			{ISO_LAT_MEDIUM.toPattern(), "+1260.000"},
			{ISO_LAT_LONG.toPattern(), "+125960.00"},
			{"D M", "12 -1"}, {"d m", "12 60"},
			{"d m s", "12 59 60"}, {"D M S", "12 59 -1"},
			{"D M", "12 -0"}, {"d m", "12 -0"},
			{"D M S", "12 0 -0"}, {"d m s", "12 0 -0"},
			{ISO_LAT_SHORT.toPattern(), "+91.00"},
			{ISO_LAT_SHORT.toPattern(), "-91.00"},
			{ISO_LON_SHORT.toPattern(), "+181.00"},
			{ISO_LON_SHORT.toPattern(), "-181.00"},
			{ISO_LAT_MEDIUM.toPattern(), "+9000.001"},
			{ISO_LON_LONG.toPattern(), "+1800000.01"}
		};
	}

	@Test(dataProvider = "illegalOptionalPatterns")
	public void illegalOptionalPattern(final String pattern) {
		assertThrows(IllegalArgumentException.class, () -> ofPattern(pattern));
	}

	@DataProvider
	public Object[] illegalOptionalPatterns() {
		return new String[] {"D[D]", "[M]", "D.D[ M]", "[+DX]", "d[d]", "[m]", "d.d[ m]", "[+dx]"};
	}

	@Test(dataProvider = "isoLocations")
	public void isoLocation(
		final LocationFormatter formatter,
		final String coordinates,
		final String elevation
	) {
		final Location withElevation = location(12.5, 56.5, 0);
		final Location withoutElevation = Location.of(
			Latitude.ofDegrees(12.5), Longitude.ofDegrees(56.5)
		);
		assertEquals(formatter.format(withoutElevation), coordinates + "/");
		assertEquals(formatter.parse(coordinates + "/"), withoutElevation);
		final String elevated = coordinates + elevation + "CRSWGS_84/";
		assertEquals(formatter.format(withElevation), elevated);
		assertEquals(formatter.parse(elevated), withElevation);
		assertThrows(ParseException.class, () -> formatter.parse(coordinates));
	}

	@DataProvider
	public Object[][] isoLocations() {
		return new Object[][] {
			{ISO_SHORT, "+12.50+056.50", "+0"},
			{ISO_MEDIUM, "+1230.000+05630.000", "+0.0"},
			{ISO_LONG, "+123000.00+0563000.00", "+0.00"}
		};
	}

	@Test
	public void fixedWidthAtNonzeroPosition() {
		final ParsePosition pos = new ParsePosition(2);
		assertEquals(ISO_LAT_SHORT.parse("xx+12.34tail", pos), latitude(12.34));
		assertEquals(pos.getIndex(), 8);
	}

	@Test(dataProvider = "emptyPatterns")
	public void emptyLocationRoundTrip(final String pattern) {
		final var formatter = ofPattern(pattern);
		final var empty = Location.of(null, null);
		assertEquals(formatter.format(empty), "");
		assertEquals(formatter.parse(""), empty);

		final var pos = new ParsePosition(2);
		assertEquals(formatter.parse("xx", pos), empty);
		assertEquals(pos.getIndex(), 2);
	}

	@DataProvider
	public Object[] emptyPatterns() {
		return new String[] {"", "[]", "[D]", "[DX]", "[D MM]", "[d mm]", "[D][d]"};
	}

	@Test
	public void requiredFieldAtEndOfInput() {
		assertThrows(ParseException.class, () -> ofPattern("D").parse(""));
		assertThrows(ParseException.class, () -> ofPattern("DX").parse("12"));
		assertThrows(ParseException.class, () -> ofPattern("'text'").parse(""));
	}

	@Test
	public void invalidParsePosition() {
		assertThrows(IndexOutOfBoundsException.class,
			() -> ofPattern("[D]").parse("12", new ParsePosition(-1)));
		assertThrows(IndexOutOfBoundsException.class,
			() -> ofPattern("[D]").parse("12", new ParsePosition(3)));
	}

	@Test
	public void outOfRangeParsePosition() {
		final var pos = new ParsePosition(2);
		assertThrows(ParseException.class,
			() -> ISO_LAT_SHORT.parse("xx+91.00tail", pos));
		assertEquals(pos.getErrorIndex(), 8);
	}

	@Test
	public void longitudeDegreesAndMinutes() {
		assertEquals(longitude(12, 30), longitude(12.5));
		assertEquals(longitude(-12, 30), longitude(-12.5));
		assertEquals(longitude(0, 30), longitude(0.5));
		assertEquals(longitude(-0.0, 30), longitude(-0.5));
	}

	@Test
	public void longitudeDegreesMinutesAndSeconds() {
		assertEquals(longitude(12, 30, 0), longitude(12.5));
		assertEquals(longitude(-12, 30, 0), longitude(-12.5));
		assertEquals(longitude(-0.0, 30, 0), longitude(-0.5));
		assertEquals(longitude(-0.0, 0, 36), longitude(-0.01));
	}
}
