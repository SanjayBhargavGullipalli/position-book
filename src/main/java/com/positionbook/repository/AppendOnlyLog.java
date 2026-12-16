package com.positionbook.repository;

import java.util.AbstractList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * A list that only grows, so a snapshot needs no copy.
 *
 * <p>{@link #add} and {@link #snapshot} need the caller's lock. A snapshot can be read without it.
 *
 * @author Sanjay Bhargav Gullipalli
 */
final class AppendOnlyLog<T> {

	private Object[] elements = new Object[8];
	private int size;

	/**
	 * Adds at the end, doubling the array when it is full. Elements already added are never changed.
	 */
	void add(T element) {
		if (size == elements.length) {
			elements = Arrays.copyOf(elements, size * 2);
		}
		elements[size++] = element;
	}

	/**
	 * A read-only view of the elements added so far. Nothing is copied, and later adds
	 * cannot change what the view shows.
	 */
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
