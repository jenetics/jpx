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

import static java.lang.Math.abs;
import static java.math.RoundingMode.DOWN;
import static java.math.RoundingMode.HALF_EVEN;
import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Represents one of the existing location fields: latitude, longitude and
 * elevation.
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @version 4.0
 * @since 1.4
 */
abstract sealed class Field
	implements Format
	permits
		Elevation,
		LatitudeDegree,
		LatitudeMinute,
		LatitudeSecond,
		LongitudeDegree,
		LongitudeMinute,
		LongitudeSecond
{

	private static final DecimalFormatSymbols SYMBOLS =
		DecimalFormatSymbols.getInstance(Locale.US);

	private final String _pattern;
	private final char _type;

	private boolean _prefixSign = false;
	private boolean _absolute = false;

	// Units per degree and decimal places of the finest coordinate field.
	private int _coordinateScale;
	private int _coordinateFractionDigits;

	private final AtomicReference<NumberFormat> _format = new AtomicReference<>();

	Field(final String pattern, final char type) {
		_pattern = requireNonNull(pattern);
		_type = type;
		_format.set(new DecimalFormat(toDecimalPattern(pattern, type), SYMBOLS));
	}

	private static String toDecimalPattern(final String pattern, final char type) {
		return pattern.replace(type, '0');
	}

	final void setPrefixSign(final boolean b) {
		_prefixSign = b;

		final String decimalPattern = toDecimalPattern(_pattern, _type);
		final String pattern = _prefixSign
			? "+%1$s;-%1$s".formatted(decimalPattern)
			:  decimalPattern;

		setFormat(new DecimalFormat(pattern, SYMBOLS));
	}

	final boolean isPrefixSign() {
		return _prefixSign;
	}

	final void setAbsolute(final boolean b) {
		_absolute = b;
	}

	final boolean isAbsolute() {
		return _absolute;
	}

	final void setTruncate(final boolean b) {
		_format.get().setRoundingMode(b ? DOWN : HALF_EVEN);
	}

	final void setFormat(final NumberFormat format) {
		_format.set(requireNonNull(format));
	}

	final int getMinimumFractionDigits() {
		return _format.get().getMinimumFractionDigits();
	}

	@Override
	public String toPattern() {
		return _pattern;
	}

	/**
	 * Formatting the given double value with the field formatter.
	 *
	 * @param value the double value to format
	 * @return the formatted double value
	 */
	final String format(final double value) {
		synchronized (_format) {
			return _format.get().format(value);
		}
	}

	/**
	 * Parsers the given input string.
	 *
	 * @param in the input string to parse
	 * @param pos the parse position
	 * @return the parsed double value
	 */
	final double parse(final CharSequence in, final ParsePosition pos) {
		final int start = pos.getIndex();
		String input = in.toString();
		final boolean strictWidth = 1 < _format.get().getMinimumIntegerDigits();
		final int end = strictWidth ? start + toPattern().length() : in.length();
		if (end > in.length()) {
			throw parseError(in, pos, start);
		}
		if (strictWidth) {
			input = input.substring(0, end);
		}

		final Number number = parse0(input, pos);
		if (number == null || start == pos.getIndex()) {
			throw parseError(in, pos, start);
		}

		final double value = number.doubleValue();
		if (!Double.isFinite(value) || strictWidth &&
			(pos.getIndex() != end ||
				!format(value).equals(input.substring(start, end))))
		{
			throw parseError(in, pos, start);
		}
		if ((_type == 'M' || _type == 'S' || _type == 'm' || _type == 's') &&
			(value < 0 || value >= 60))
		{
			throw parseError(in, pos, start);
		}

		return value;
	}

	private ParseException parseError(
		final CharSequence in,
		final ParsePosition pos,
		final int index
	) {
		pos.setErrorIndex(index);
		return new ParseException("Invalid " + toPattern(), in, index);
	}

	private Number parse0(final String value, final ParsePosition pos) {
		synchronized (_format) {
			return _format.get().parse(value, pos);
		}
	}


	final void setCoordinatePrecision(final int scale, final int fractionDigits) {
		_coordinateScale = scale;
		_coordinateFractionDigits = fractionDigits;
	}

	// Round the whole coordinate before extracting its fields, so that a
	// rounded 60 seconds or minutes carries into the preceding field.
	private BigDecimal roundedCoordinate(final double degrees) {
		return BigDecimal.valueOf(abs(degrees))
			.multiply(BigDecimal.valueOf(_coordinateScale))
			.setScale(_coordinateFractionDigits, HALF_EVEN);
	}

	final double toDegrees(final double degrees) {
		return _coordinateScale == 0
			? degrees
			: Math.copySign(
				roundedCoordinate(degrees)
					.divideToIntegralValue(BigDecimal.valueOf(_coordinateScale))
					.doubleValue(),
				degrees
			);
	}

	final double toMinutes(final double degrees) {
		final BigDecimal value = roundedCoordinate(degrees);
		return (_coordinateScale == 60
			? value
			: value.divideToIntegralValue(BigDecimal.valueOf(60)))
			.remainder(BigDecimal.valueOf(60))
			.doubleValue();
	}

	final double toSeconds(final double degrees) {
		return roundedCoordinate(degrees)
			.remainder(BigDecimal.valueOf(60))
			.doubleValue();
	}

	static Optional<Field> ofPattern(final String pattern) {
		// TODO better?
		for (int i = 0; i < pattern.length(); ++i) {
			switch (pattern.charAt(i)) {
				case 'L': {
					final String p = pattern.replace('L', 'D');
					return Optional.of(new LatitudeDegree(p));
				}
				case 'D': return Optional.of(new LatitudeDegree(pattern));
				case 'M': return Optional.of(new LatitudeMinute(pattern));
				case 'S': return Optional.of(new LatitudeSecond(pattern));
				case 'l': {
					final String p = pattern.replace('l','d');
					return Optional.of(new LongitudeDegree(p));
				}
				case 'd': return Optional.of(new LongitudeDegree(pattern));
				case 'm': return Optional.of(new LongitudeMinute(pattern));
				case 's': return Optional.of(new LongitudeSecond(pattern));
				case 'E': return Optional.of(new Elevation(pattern));
				case 'H': {
					final String p = pattern.replace('H', 'E');
					return Optional.of(new Elevation(p));
				}
			}
		}

		return Optional.empty();
	}

}
