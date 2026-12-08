package ec.edu.espe.provstock.view;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Pachacama Andres, ByteWorks, @ESPE
 */
public class ReportTableBuilderTest {

    private AppContext context;
    private ReportTableBuilder instance;

    //creates the context with the sample data and logs in as owner (only the owner makes reports)
    private void createBuilder() {
        context = new AppContext();
        new SampleData(context).load();
        context.getAccessManager().logout();
        context.getAccessManager().login("owner", "Owner2026");
        instance = new ReportTableBuilder(context.getReportGenerator());
    }

    /**
     * Test of REPORTS, of class ReportTableBuilder.
     */
    @Test
    public void testReportsGood1() {
        assertEquals(7, ReportTableBuilder.REPORTS.length);
        assertEquals("Inventario", ReportTableBuilder.REPORTS[ReportTableBuilder.INVENTORY]);
    }

    /**
     * Test of build method, of class ReportTableBuilder.
     */
    @Test
    public void testBuildInventoryGood1() {
        createBuilder();
        ReportTable result = instance.build(ReportTableBuilder.INVENTORY, null, null);
        int products = context.getProductCatalog().getActiveProducts().size();
        assertEquals(products, result.getDataRowCount());
        assertEquals(ReportTable.RowType.TOTAL, result.getRowType(products));
    }

    /**
     * Test of build method, of class ReportTableBuilder.
     */
    @Test
    public void testBuildSalesBad1() {
        createBuilder();
        LocalDate today = LocalDate.now();
        assertThrows(IllegalArgumentException.class, () -> instance.build(0, today, today.minusDays(1)));
    }

    /**
     * Test of build method, of class ReportTableBuilder.
     */
    @Test
    public void testBuildInventoryBad1() {
        createBuilder();
        ReportTable result = instance.build(ReportTableBuilder.INVENTORY, null, null);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        String expResult = "7";
        String result1 = result.getFigure(0);
        assertEquals(expResult, result1);
    }

    /**
     * Test of apply method, of class Cube3D: four turns of the same layer put the cube back.
     */
    @Test
    public void testCubeApplyGood1() {
        Cube3D cube = Cube3D.logo();
        List<int[]> before = new ArrayList<>();
        for (Cube3D.Block block : cube.getBlocks()) {
            before.add(new int[]{block.getX(), block.getY(), block.getZ()});
        }
        Cube3D.Twist twist = new Cube3D.Twist(1, 2, 1);
        for (int i = 0; i < 4; i++) {
            cube.apply(twist);
        }
        for (int i = 0; i < before.size(); i++) {
            Cube3D.Block block = cube.getBlocks().get(i);
            assertEquals(Arrays.toString(before.get(i)), Arrays.toString(new int[]{block.getX(), block.getY(), block.getZ()}));
        }
    }

    /**
     * Test of mainCube method, of class Cube3D.
     */
    @Test
    public void testMainCubeBad1() {
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        int expResult = 9;
        int result = Cube3D.mainCube().getBlocks().size();
        assertEquals(expResult, result);
    }
}
