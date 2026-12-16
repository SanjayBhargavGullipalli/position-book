package com.positionbook.repository;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests the append only list that backs every position's history: a snapshot must stay the same
 * while more elements are added, and it must be read only.
 *
 * @author Sanjay Bhargav Gullipalli
 */
class AppendOnlyLogTest {

	private final AppendOnlyLog<Integer> log = new AppendOnlyLog<>();

	/**
	 * Adding enough elements to grow the array does not change an earlier snapshot.
	 */
	@Test
	void aSnapshotDoesNotSeeLaterAdditions() {
		log.add(1);
		List<Integer> snapshot = log.snapshot();

		IntStream.rangeClosed(2, 100).forEach(log::add); // far enough to grow the array several times

		assertThat(snapshot).containsExactly(1);
		assertThat(log.snapshot()).hasSize(100).startsWith(1, 2, 3).endsWith(100);
	}

	/**
	 * Reading beyond the size the snapshot had fails, even though the log has grown.
	 */
	@Test
	void aSnapshotCannotReadPastItsSize() {
		log.add(1);
		List<Integer> snapshot = log.snapshot();
		log.add(2);

		assertThatThrownBy(() -> snapshot.get(1)).isInstanceOf(IndexOutOfBoundsException.class);
	}

	/**
	 * Adding to or clearing a snapshot is not allowed.
	 */
	@Test
	void aSnapshotIsReadOnly() {
		log.add(1);

		assertThatThrownBy(() -> log.snapshot().add(2)).isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> log.snapshot().clear()).isInstanceOf(UnsupportedOperationException.class);
	}

}
