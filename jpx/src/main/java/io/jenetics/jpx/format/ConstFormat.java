/*
 * Java GPX Library (@__identifier__@).
 * Copyright (c) @__year__@ Franz Wilhelmstötter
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
 *
 * Author:
 *    Franz Wilhelmstötter (franz.wilhelmstoetter@gmail.com)
 */
package io.jenetics.jpx.format;

import static java.util.Objects.requireNonNull;
import static io.jenetics.jpx.format.LocationFormatter.PROTECTED_CHARS;

import java.text.ParsePosition;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A format object which returns a constant value.
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @version 2.2
 * @since 1.4
 */
final class ConstFormat implements Format {

	private final String _value;

	/**
	 * Create a new <em>constant</em> location format object.
	 *
	 * @param value the constant value, returned by the
	 *        {@link Format#format(Location)} method
	 */
	private ConstFormat(final String value) {
		_value = requireNonNull(value);
	}

	@Override
	public Optional<String> format(final Location value) {
		return Optional.of(_value);
	}

	@Override
	public void parse(
		final CharSequence in,
		final ParsePosition pos,
		final LocationBuilder builder
	) {
		final int start = pos.getIndex();
		final int end = start + _value.length();

		if (end > in.length() ||
			!in.subSequence(start, end).toString().equals(_value))
		{
			pos.setErrorIndex(start);
			throw new ParseException(
				String.format("Not found constant '%s'", _value), in, start
			);
		}
		pos.setIndex(end);
	}

	@Override
	public String toPattern() {
		return escape(_value);
	}

	private static String escape(final String value) {
		final StringBuilder out = new StringBuilder();
		boolean quoted = false;
		for (int i = 0; i < value.length(); ++i) {
			final char c = value.charAt(i);
			if (PROTECTED_CHARS.contains(c)) {
				quoted = true;
			}
			if (c == '\'') {
				out.append(c);
			}
			out.append(c);
		}

		return quoted
			? "'" + out + "'"
			: out.toString();
	}

	// Adjacent literals must be escaped together: otherwise closing and opening
	// quotes can become an escaped apostrophe when their patterns are joined.
	static List<Format> merge(final List<Format> formats) {
		final var merged = new ArrayList<Format>();
		final var literal = new StringBuilder();
		for (var format : formats) {
			if (format instanceof ConstFormat constant) {
				literal.append(constant._value);
			} else {
				if (!literal.isEmpty()) {
					merged.add(of(literal.toString()));
					literal.setLength(0);
				}
				merged.add(format);
			}
		}
		if (!literal.isEmpty()) {
			merged.add(of(literal.toString()));
		}
		return List.copyOf(merged);
	}

	static ConstFormat of(final String value) {
		return new ConstFormat(value);
	}

}
