package com.urntt.modlist.gametest;

import org.jspecify.annotations.Nullable;

/**
 * Where vanilla drew the last tooltip, recorded on the render thread.
 */
public final class TooltipRecorder {
	/** Vanilla's padding around a tooltip's text ({@code TooltipRenderUtil}). */
	private static final int PADDING = 3;

	private static volatile @Nullable Frame last;

	private TooltipRecorder() {
	}

	public static void record(final int x, final int y, final int textWidth, final int textHeight, final int lines,
			final int screenWidth, final int screenHeight) {
		last = new Frame(x - PADDING, y - PADDING, x + textWidth + PADDING, y + textHeight + PADDING, lines,
				screenWidth, screenHeight);
	}

	public static void clear() {
		last = null;
	}

	public static @Nullable Frame last() {
		return last;
	}

	/** A tooltip's visible frame in GUI coordinates, with its line count and the size of the screen it was drawn on. */
	public record Frame(int left, int top, int right, int bottom, int lines, int screenWidth, int screenHeight) {
		public boolean insideScreen() {
			return this.left >= 0 && this.top >= 0 && this.right <= this.screenWidth && this.bottom <= this.screenHeight;
		}
	}
}
