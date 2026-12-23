/*******************************************************************************
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.mylyn.wikitext.markdown.internal.block;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.eclipse.mylyn.wikitext.markdown.internal.util.LookAheadReader;
import org.eclipse.mylyn.wikitext.markdown.internal.util.ReadAheadBlock;
import org.eclipse.mylyn.wikitext.parser.Attributes;
import org.eclipse.mylyn.wikitext.parser.DocumentBuilder.BlockType;

/**
 * A block that parses GitHub Flavored Markdown (GFM) pipe tables. It starts only on a line containing a pipe that is followed by a
 * delimiter row (e.g. <code>|---|---|</code>).
 */
public class TableBlock extends NestableBlock implements ReadAheadBlock {

	private static final Pattern DELIMITER_ROW_PATTERN = Pattern.compile(
			"^\\|?\\s*:?-{3,}:?\\s*(\\|\\s*:?-{3,}:?\\s*)*\\|?$"); //$NON-NLS-1$

	private int blockLineCount;

	private int columnCount;

	@Override
	public boolean canStart(String line, int lineOffset, LookAheadReader lookAheadReader) {
		blockLineCount = 0;
		if (line.indexOf('|', lineOffset) == -1) {
			return false;
		}
		String nextLine = lookAheadReader.lookAhead();
		if (nextLine == null || nextLine.length() < lineOffset) {
			return false;
		}
		String text = nextLine.substring(lineOffset);
		// Require at least one pipe to distinguish from a thematic break or an underlined heading.
		return text.indexOf('|') != -1 && DELIMITER_ROW_PATTERN.matcher(text.trim()).matches();
	}

	@Override
	public boolean canStart(String line, int lineOffset) {
		String message = "Read-ahead required, call canStart(String, int, LookAheadReader) instead."; //$NON-NLS-1$
		throw new UnsupportedOperationException(message);
	}

	@Override
	protected int processLineContent(String line, int offset) {
		if (blockLineCount == 0) {
			builder.beginBlock(BlockType.TABLE, new Attributes());
			columnCount = emitRow(line, offset, BlockType.TABLE_CELL_HEADER, -1);
		} else if (blockLineCount > 1) {
			// Per GFM: an empty line or a line without a pipe ends the table.
			if (markupLanguage.isEmptyLine(line.substring(offset)) || line.indexOf('|', offset) == -1) {
				setClosed(true);
				return offset;
			}
			emitRow(line, offset, BlockType.TABLE_CELL_NORMAL, columnCount);
		}
		blockLineCount++;
		return -1;
	}

	private int emitRow(String line, int offset, BlockType cellType, int cellCount) {
		List<int[]> cells = parseCells(line, offset);
		int count = cellCount < 0 ? cells.size() : cellCount;
		state.setLineCharacterOffset(offset);
		builder.beginBlock(BlockType.TABLE_ROW, new Attributes());
		for (int i = 0; i < count; i++) {
			int[] cell = i < cells.size() ? cells.get(i) : new int[] { line.length(), line.length() };
			state.setLineCharacterOffset(cell[0]);
			builder.beginBlock(cellType, new Attributes());
			// Emit the cell in place so that locator offsets match the document.
			markupLanguage.emitMarkupLine(getParser(), state, line.substring(0, cell[1]), cell[0]);
			builder.endBlock(); // table cell
		}
		builder.endBlock(); // table row
		return count;
	}

	/**
	 * Returns the <code>[start, end)</code> ranges of the trimmed cells of a table line. Backslash-escaped pipes (<code>\|</code>) do
	 * not separate cells.
	 */
	private static List<int[]> parseCells(String line, int offset) {
		List<int[]> segments = new ArrayList<>();
		int segmentStart = offset;
		boolean escaped = false;
		for (int i = offset; i < line.length(); i++) {
			char c = line.charAt(i);
			if (escaped) {
				escaped = false;
			} else if (c == '\\') {
				escaped = true;
			} else if (c == '|') {
				segments.add(new int[] { segmentStart, i });
				segmentStart = i + 1;
			}
		}
		segments.add(new int[] { segmentStart, line.length() });

		List<int[]> cells = new ArrayList<>();
		for (int i = 0; i < segments.size(); i++) {
			int start = segments.get(i)[0];
			int end = segments.get(i)[1];
			while (start < end && Character.isWhitespace(line.charAt(start))) {
				start++;
			}
			while (end > start && Character.isWhitespace(line.charAt(end - 1))) {
				end--;
			}
			boolean blank = start == end;
			// Leading and trailing pipes are optional and do not open an extra cell.
			if (blank && ((i == 0 && segments.size() > 1) || (i == segments.size() - 1 && i > 0))) {
				continue;
			}
			cells.add(new int[] { start, end });
		}
		return cells;
	}

	@Override
	public void setClosed(boolean closed) {
		if (closed && !isClosed()) {
			builder.endBlock(); // table
		}
		super.setClosed(closed);
	}
}
