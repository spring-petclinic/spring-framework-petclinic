package org.springframework.samples.petclinic.repository.jdbc;

import org.junit.jupiter.api.Test;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.samples.petclinic.repository.jdbc.OneToManyResultSetExtractor.ExpectedResults;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link OneToManyResultSetExtractor}.
 */
class OneToManyResultSetExtractorTests {

    private static final RowMapper<TestRoot> ROOT_MAPPER =
        (rs, rowNum) -> new TestRoot(rs.getInt("root_id"), rs.getString("root_name"), rowNum, new ArrayList<>());

    private static final RowMapper<TestChild> CHILD_MAPPER =
        (rs, rowNum) -> new TestChild(rs.getString("child_name"), rowNum);

    @Test
    void shouldExtractMultipleRootsWithAndWithoutChildrenAndTrackRowNumbers() throws SQLException {
        ResultSet rs = mockResultSet(new Object[][]{
            {1, "Alice", 1, "c1"},
            {1, "Alice", 1, "c2"},
            {2, "Bob", null, null},
            {3, "Charlie", 3, "c3"}
        });

        List<TestRoot> results = new TestExtractor().extractData(rs);

        assertThat(results).hasSize(3);

        TestRoot alice = results.get(0);
        assertThat(alice.id()).isEqualTo(1);
        assertThat(alice.name()).isEqualTo("Alice");
        assertThat(alice.rowNum()).isEqualTo(1);
        assertThat(alice.children()).containsExactly(new TestChild("c1", 1), new TestChild("c2", 2));

        TestRoot bob = results.get(1);
        assertThat(bob.id()).isEqualTo(2);
        assertThat(bob.name()).isEqualTo("Bob");
        assertThat(bob.rowNum()).isEqualTo(3);
        assertThat(bob.children()).isEmpty();

        TestRoot charlie = results.get(2);
        assertThat(charlie.id()).isEqualTo(3);
        assertThat(charlie.name()).isEqualTo("Charlie");
        assertThat(charlie.rowNum()).isEqualTo(4);
        assertThat(charlie.children()).containsExactly(new TestChild("c3", 4));
    }

    @Test
    void shouldReturnEmptyListForAnyAndOneOrNoneWhenResultSetIsEmpty() throws SQLException {
        assertThat(new TestExtractor(ExpectedResults.ANY).extractData(mockResultSet(new Object[0][]))).isEmpty();
        assertThat(new TestExtractor(ExpectedResults.ONE_OR_NONE).extractData(mockResultSet(new Object[0][]))).isEmpty();
    }

    @Test
    void shouldThrowWhenResultSetIsEmptyAndAtLeastOneResultIsExpected() throws SQLException {
        ResultSet emptyForOneAndOnlyOne = mockResultSet(new Object[0][]);
        TestExtractor oneAndOnlyOne = new TestExtractor(ExpectedResults.ONE_AND_ONLY_ONE);
        assertThatThrownBy(() -> oneAndOnlyOne.extractData(emptyForOneAndOnlyOne))
            .isInstanceOf(IncorrectResultSizeDataAccessException.class)
            .extracting("expectedSize", "actualSize")
            .containsExactly(1, 0);

        ResultSet emptyForAtLeastOne = mockResultSet(new Object[0][]);
        TestExtractor atLeastOne = new TestExtractor(ExpectedResults.AT_LEAST_ONE);
        assertThatThrownBy(() -> atLeastOne.extractData(emptyForAtLeastOne))
            .isInstanceOf(IncorrectResultSizeDataAccessException.class)
            .extracting("expectedSize", "actualSize")
            .containsExactly(1, 0);
    }

    @Test
    void shouldAcceptSingleRootForAllExpectedResultsModes() throws SQLException {
        Object[][] singleRoot = new Object[][]{{1, "Alice", 1, "c1"}};

        for (ExpectedResults mode : ExpectedResults.values()) {
            List<TestRoot> results = new TestExtractor(mode).extractData(mockResultSet(singleRoot));
            assertThat(results).hasSize(1);
            assertThat(results.get(0).children()).containsExactly(new TestChild("c1", 1));
        }
    }

    @Test
    void shouldValidateMultipleRootsAccordingToExpectedResults() throws SQLException {
        Object[][] twoRoots = new Object[][]{
            {1, "Alice", 1, "c1"},
            {2, "Bob", null, null}
        };

        assertThat(new TestExtractor(ExpectedResults.ANY).extractData(mockResultSet(twoRoots))).hasSize(2);
        assertThat(new TestExtractor(ExpectedResults.AT_LEAST_ONE).extractData(mockResultSet(twoRoots))).hasSize(2);

        ResultSet rsForOneAndOnlyOne = mockResultSet(twoRoots);
        TestExtractor oneAndOnlyOne = new TestExtractor(ExpectedResults.ONE_AND_ONLY_ONE);
        assertThatThrownBy(() -> oneAndOnlyOne.extractData(rsForOneAndOnlyOne))
            .isInstanceOf(IncorrectResultSizeDataAccessException.class)
            .extracting("expectedSize", "actualSize")
            .containsExactly(1, 2);

        ResultSet rsForOneOrNone = mockResultSet(twoRoots);
        TestExtractor oneOrNone = new TestExtractor(ExpectedResults.ONE_OR_NONE);
        assertThatThrownBy(() -> oneOrNone.extractData(rsForOneOrNone))
            .isInstanceOf(IncorrectResultSizeDataAccessException.class)
            .extracting("expectedSize", "actualSize")
            .containsExactly(1, 2);
    }

    @Test
    void shouldRejectNullMappersInConstructor() {
        assertThatIllegalArgumentException()
            .isThrownBy(() -> new TestExtractor(null, CHILD_MAPPER, ExpectedResults.ANY));
        assertThatIllegalArgumentException()
            .isThrownBy(() -> new TestExtractor(ROOT_MAPPER, null, ExpectedResults.ANY));
    }

    private static ResultSet mockResultSet(Object[][] rows) throws SQLException {
        ResultSet rs = mock(ResultSet.class);
        AtomicInteger cursor = new AtomicInteger(-1);
        when(rs.next()).thenAnswer(invocation -> cursor.incrementAndGet() < rows.length);
        when(rs.getInt("root_id")).thenAnswer(invocation -> (Integer) rows[cursor.get()][0]);
        when(rs.getString("root_name")).thenAnswer(invocation -> (String) rows[cursor.get()][1]);
        when(rs.getObject("child_fk")).thenAnswer(invocation -> rows[cursor.get()][2]);
        when(rs.getString("child_name")).thenAnswer(invocation -> (String) rows[cursor.get()][3]);
        return rs;
    }

    private record TestRoot(int id, String name, int rowNum, List<TestChild> children) {
    }

    private record TestChild(String name, int rowNum) {
    }

    private static final class TestExtractor extends OneToManyResultSetExtractor<TestRoot, TestChild, Integer> {

        TestExtractor() {
            super(ROOT_MAPPER, CHILD_MAPPER);
        }

        TestExtractor(ExpectedResults expectedResults) {
            super(ROOT_MAPPER, CHILD_MAPPER, expectedResults);
        }

        TestExtractor(RowMapper<TestRoot> rootMapper, RowMapper<TestChild> childMapper, ExpectedResults expectedResults) {
            super(rootMapper, childMapper, expectedResults);
        }

        @Override
        protected Integer mapPrimaryKey(ResultSet rs) throws SQLException {
            return rs.getInt("root_id");
        }

        @Override
        protected Integer mapForeignKey(ResultSet rs) throws SQLException {
            return (Integer) rs.getObject("child_fk");
        }

        @Override
        protected void addChild(TestRoot root, TestChild child) {
            root.children().add(child);
        }
    }

}
