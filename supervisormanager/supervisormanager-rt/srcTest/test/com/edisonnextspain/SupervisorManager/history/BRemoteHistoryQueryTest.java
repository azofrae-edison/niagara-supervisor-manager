package test.com.edisonnextspain.supervisormanager.history;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import com.edisonnextspain.supervisormanager.history.BRemoteHistorySync;
import com.tridium.nd.history.BNiagaraHistoryDeviceExt;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import javax.baja.collection.BITable;
import javax.baja.collection.Column;
import javax.baja.collection.ColumnList;
import javax.baja.collection.Row;
import javax.baja.collection.TableCursor;
import javax.baja.history.BHistoryId;
import javax.baja.nre.annotations.NiagaraType;
import javax.baja.sys.BFacets;
import javax.baja.sys.BObject;
import javax.baja.sys.BString;
import javax.baja.sys.BValue;
import javax.baja.sys.BIObject;
import javax.baja.sys.Context;
import javax.baja.sys.Sys;
import javax.baja.sys.Type;
import javax.baja.test.BTestNg;
import org.testng.Assert;
import org.testng.annotations.Test;

@NiagaraType
@Test(groups = { "ci" })
public class BRemoteHistoryQueryTest extends BTestNg {
    public void queryParsesRowsAndFiltersLocalStation() throws Exception {
        BHistoryId remote = BHistoryId.make("remoteDevice", "history");
        BHistoryId local = BHistoryId.make("supervisor", "localHistory");
        TestQuerySync sync = new TestQuerySync();
        FakeTable table = new FakeTable(2, Arrays.asList(
                remote.encodeToString(),
                local.encodeToString()));
        sync.result = table;

        Set<BHistoryId> ids = sync.query(new BNiagaraHistoryDeviceExt(), "supervisor");

        assertEquals(ids, Collections.singleton(remote));
        assertTrue(table.cursor.closed);
    }

    public void queryReturnsNoIdsWhenOnlyLocalHistoriesExist() throws Exception {
        TestQuerySync sync = new TestQuerySync();
        sync.result = new FakeTable(
                2,
                Collections.singletonList(BHistoryId.make("supervisor", "localHistory")
                        .encodeToString()));

        assertTrue(sync.query(new BNiagaraHistoryDeviceExt(), "supervisor").isEmpty());
    }

    public void queryRejectsNonTableAndInvalidSchemas() throws Exception {
        TestQuerySync sync = new TestQuerySync();
        sync.result = BString.make("not a table");
        IllegalStateException nonTable = Assert.expectThrows(
                IllegalStateException.class,
                () -> sync.query(new BNiagaraHistoryDeviceExt(), "supervisor"));
        assertTrue(nonTable.getMessage().contains("did not return a table"));

        sync.result = new FakeTable(1, Collections.<String>emptyList());
        IllegalStateException invalidSchema = Assert.expectThrows(
                IllegalStateException.class,
                () -> sync.query(new BNiagaraHistoryDeviceExt(), "supervisor"));
        assertTrue(invalidSchema.getMessage().contains("invalid schema"));
    }

    public void queryRejectsEmptyIdentityAndAlwaysClosesCursor() throws Exception {
        TestQuerySync sync = new TestQuerySync();
        FakeTable table = new FakeTable(2, Collections.singletonList(null));
        sync.result = table;

        IllegalStateException error = Assert.expectThrows(
                IllegalStateException.class,
                () -> sync.query(new BNiagaraHistoryDeviceExt(), "supervisor"));

        assertTrue(error.getMessage().contains("empty ID"));
        assertTrue(table.cursor.closed);
    }

    public void queryRejectsInvalidHistoryIdentity() throws Exception {
        TestQuerySync sync = new TestQuerySync();
        sync.result = new FakeTable(2, Collections.singletonList("invalid"));

        Assert.expectThrows(
                RuntimeException.class,
                () -> sync.query(new BNiagaraHistoryDeviceExt(), "supervisor"));
    }

    private static final class TestQuerySync extends BRemoteHistorySync {
        private BObject result;

        @Override
        protected BObject queryHistoryTable(BNiagaraHistoryDeviceExt extension) {
            return result;
        }

        private Set<BHistoryId> query(
                BNiagaraHistoryDeviceExt extension,
                String localStationName) throws Exception {
            return super.queryHistoryIds(extension, localStationName);
        }
    }

    private static final class FakeTable extends BObject implements BITable<BIObject> {
        private final FakeColumns columns;
        private final List<String> values;
        private final FakeCursor cursor;

        private FakeTable(int columnCount, List<String> values) {
            this.columns = new FakeColumns(columnCount);
            this.values = values;
            this.cursor = new FakeCursor(this, values);
        }

        @Override
        public TableCursor<BIObject> cursor() {
            return cursor;
        }

        @Override
        public ColumnList getColumns() {
            return columns;
        }

        @Override
        public BFacets getTableFacets() {
            return BFacets.NULL;
        }
    }

    private static final class FakeCursor extends javax.baja.collection.AbstractTableCursor<BIObject> {
        private final List<String> values;
        private int index = -1;
        private boolean closed;

        private FakeCursor(BITable<BIObject> table, List<String> values) {
            super(table);
            this.values = values;
        }

        @Override
        protected boolean advanceCursor() {
            return ++index < values.size();
        }

        @Override
        public Row<BIObject> row() {
            return null;
        }

        @Override
        public BIObject cell(Column column) {
            String value = values.get(index);
            return value == null ? null : BString.make(value);
        }

        @Override
        protected void closeCursor() {
            closed = true;
        }
    }

    private static final class FakeColumns implements ColumnList {
        private final Column[] columns;

        private FakeColumns(int count) {
            columns = new Column[count];
            for (int i = 0; i < count; i++) {
                columns[i] = new FakeColumn("column" + i);
            }
        }

        @Override
        public int size() {
            return columns.length;
        }

        @Override
        public Column get(int index) {
            return columns[index];
        }

        @Override
        public Column get(String name) {
            for (Column column : columns) {
                if (column.getName().equals(name)) {
                    return column;
                }
            }
            return null;
        }

        @Override
        public int indexOf(String name) {
            for (int i = 0; i < columns.length; i++) {
                if (columns[i].getName().equals(name)) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public Column[] list() {
            return columns.clone();
        }
    }

    private static final class FakeColumn implements Column {
        private final String name;

        private FakeColumn(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getDisplayName(Context context) {
            return name;
        }

        @Override
        public Type getType() {
            return BString.TYPE;
        }

        @Override
        public int getFlags() {
            return 0;
        }

        @Override
        public BFacets getFacets() {
            return BFacets.NULL;
        }
    }

//region /*+ ------------ BEGIN BAJA AUTO GENERATED CODE ------------ +*/
//@formatter:off
/*@ $test.com.edisonnextspain.supervisormanager.history.BRemoteHistoryQueryTest(2979906276)1.0$ @*/
/* Generated Tue Dec 01 17:20:00 CET 2026 by Slot-o-Matic (c) Tridium, Inc. 2012-2026 */

  //region Type

  @Override
  public Type getType() { return TYPE; }
  public static final Type TYPE = Sys.loadType(BRemoteHistoryQueryTest.class);

  //endregion Type

//@formatter:on
//endregion /*+ ------------ END BAJA AUTO GENERATED CODE -------------- +*/
}
