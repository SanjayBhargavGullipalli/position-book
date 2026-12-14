package com.positionbook.repository;

import java.util.AbstractList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * A list that only grows, and can be snapshotted in constant time.
 *
 * <p>An element is never changed or removed once added, so a snapshot only has to remember the
 * array and how many elements it held. Nothing is copied.
 *
 * <p>Not thread safe by itself: {@link #add} and {@link #snapshot} need the caller's lock. A
 * snapshot, once taken under that lock, can be read without it.
 */
final class AppendOnlyLog<T> {

	private Object[] elements = new Object[8];
	private int size;

	void add(T element) {
		if (size == elements.length) {
			elements = Arrays.copyOf(elements, size * 2);
		}
		elements[size++] = element;
	}

	/** A read only view of what the log holds now. Later additions do not show in it. */
	List<T> snapshot() {
		Object[] array = elements;
		int count = size;
		return new AbstractList<>() {

			@Override
			@SuppressWarnings("unchecked")
			public T get(int index) {
				return (T) array[Objects.checkIndex(index, count)];
			}

			@Override
			public int size() {
				return count;
			}

		};
	}

}
