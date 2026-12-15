package org.libertya.api.service;

import org.junit.jupiter.api.Test;
import org.libertya.api.exception.ModelException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Las cuentas de POST /v1.0/sales que no tocan la base: el reparto en centavos, el precio unitario, el control de los
 * montos del request y el reparto de los descuentos de cabecera entre alicuotas y lineas. Corren sin base y sin Spring.
 *
 * El caso completo, con el core, esta en SaleIntegrationTests (una alicuota y un descuento). Aca van los casos que ese
 * test no cubre: varias alicuotas, dos descuentos, percepciones y redondeos.
 */
class SaleServiceAmountsTests {

    private static final int IVA21 = 1;
    private static final int IVA105 = 2;
    private static final int PERCEPTION = 3;

    private final SaleService service = new SaleService();

    // =====================================================================================================
    // allocate: reparto en centavos
    // =====================================================================================================

    @Test
    void allocateGivesTheMissingCentToTheLargestRemainder() {
        // 10,00 en 200,00 y 99,99: 6,6669 y 3,3331 -> 6,66 + 3,33 = 9,99; el centavo va al de mayor resto
        assertThat(SaleService.allocate(bd("10.00"), bds("200.00", "99.99")))
                .usingElementComparator(BigDecimal::compareTo).containsExactly(bd("6.67"), bd("3.33"));
    }

    @Test
    void allocateAlwaysAddsUpToTheTotalWithoutNegatives() {
        List<List<BigDecimal>> weightSets = Arrays.asList(
                bds("33.33", "33.33", "33.34"),
                bds("1", "2", "3", "4", "5", "6", "7"),
                bds("0.01", "1000000.00"),
                bds("0.03", "0.03", "0.03"));
        for (List<BigDecimal> weights : weightSets) {
            for (String total : new String[] { "0.01", "0.02", "0.10", "1.00", "10.01", "99.99", "12345.67" }) {
                List<BigDecimal> shares = SaleService.allocate(bd(total), weights);
                assertThat(sum(shares)).as("%s en %s", total, weights).isEqualByComparingTo(total);
                assertThat(shares).as("%s en %s", total, weights).allSatisfy(s -> assertThat(s.signum()).isNotNegative());
            }
        }
    }

    @Test
    void allocateOfTheWeightSumGivesBackTheWeights() {
        // Es lo que garantiza que cada alicuota reciba exactamente su descuento cuando hay uno solo
        List<BigDecimal> weights = bds("6.00", "4.01", "0.01");
        assertThat(SaleService.allocate(sum(weights), weights))
                .usingElementComparator(BigDecimal::compareTo).containsExactlyElementsOf(weights);
    }

    @Test
    void allocateWithZeroWeightsGivesEverythingToTheLast() {
        assertThat(SaleService.allocate(bd("5.00"), bds("0", "0")))
                .usingElementComparator(BigDecimal::compareTo).containsExactly(bd("0"), bd("5.00"));
    }

    // =====================================================================================================
    // unitPrice: el neto de la linea tiene que salir de un precio de 4 decimales
    // =====================================================================================================

    @Test
    void unitPriceReproducesTheNet() throws ModelException {
        assertThat(SaleService.unitPrice(bd("99.99"), bd("3"), "")).isEqualByComparingTo("33.33");
        // 100,00 / 7 = 14,2857; x 7 = 99,9999, que redondea a 100,00
        assertThat(SaleService.unitPrice(bd("100.00"), bd("7"), "")).isEqualByComparingTo("14.2857");
    }

    @Test
    void unitPriceRejectsANetThatFourDecimalsCannotRepresent() {
        // 0,05 / 1000 = 0,00005 -> 0,0001; x 1000 = 0,10
        assertThatThrownBy(() -> SaleService.unitPrice(bd("0.05"), bd("1000"), "Linea 1: "))
                .isInstanceOf(ModelException.class)
                .hasMessageContaining("Linea 1: el neto 0.05 no se puede representar");
    }

    // =====================================================================================================
    // validateAmounts + allocateDocumentDiscount: dos alicuotas, una percepcion y descuentos de cabecera
    // =====================================================================================================

    /**
     * IVA 21 %: lineas de 200,00 y 99,99, base autorizada 291,99 (descuento 8,00).
     * IVA 10,5 %: linea de 50,00, base autorizada 48,00 (descuento 2,00).
     * Descuentos de cabecera: 6,99 + 3,01 = 10,00. Neto 339,99, IVA 61,32 + 5,04, percepcion 10,20.
     */
    private SaleService.Plan twoRatesPlan() {
        SaleService.Plan plan = new SaleService.Plan();
        plan.lines.add(line(IVA21, "200.00"));
        plan.lines.add(line(IVA21, "99.99"));
        plan.lines.add(line(IVA105, "50.00"));
        plan.totalDiscount = bd("10.00");
        plan.taxes.put(IVA21, tax(IVA21, "291.99", "61.32", false));
        plan.taxes.put(IVA105, tax(IVA105, "48.00", "5.04", false));
        plan.taxes.put(PERCEPTION, tax(PERCEPTION, "339.99", "10.20", true));
        plan.netAmount = bd("339.99");
        plan.taxAmount = bd("66.36");
        plan.perceptionAmount = bd("10.20");
        plan.grandTotal = bd("416.55");
        return plan;
    }

    @Test
    void discountIsSpreadSoThatEachRateEndsAtItsAuthorizedBase() throws ModelException {
        SaleService.Plan plan = twoRatesPlan();
        service.validateAmounts(plan);
        service.allocateDocumentDiscount(plan);

        assertThat(plan.linesNet).isEqualByComparingTo("349.99");
        for (SaleService.TaxPlan tp : plan.taxes.values()) {
            if (tp.perception) {
                assertThat(tp.lines).isEmpty();
                continue;
            }
            BigDecimal discounted = BigDecimal.ZERO;
            for (SaleService.LinePlan lp : tp.lines) {
                assertThat(lp.documentDiscount.signum()).isNotNegative();
                discounted = discounted.add(lp.lineNet.subtract(lp.documentDiscount));
            }
            assertThat(discounted).as(tp.name).isEqualByComparingTo(tp.base);
        }
        // 8,00 en 200,00 y 99,99: 5,3335 y 2,6665 -> el centavo que falta va al de mayor resto
        assertThat(plan.lines.get(0).documentDiscount).isEqualByComparingTo("5.33");
        assertThat(plan.lines.get(1).documentDiscount).isEqualByComparingTo("2.67");
        assertThat(plan.lines.get(2).documentDiscount).isEqualByComparingTo("2.00");
    }

    @Test
    void twoHeaderDiscountsAreSplitByRateAndEachAddsUp() {
        // 6,99 en 8,00 y 2,00: 5,592 y 1,398 -> 5,59 + 1,40; el ultimo (3,01) se queda con lo que falta
        List<List<BigDecimal>> split = SaleService.splitDiscounts(bds("6.99", "3.01"), bds("8.00", "2.00"));
        assertThat(split.get(0)).usingElementComparator(BigDecimal::compareTo).containsExactly(bd("5.59"), bd("1.40"));
        assertThat(split.get(1)).usingElementComparator(BigDecimal::compareTo).containsExactly(bd("2.41"), bd("0.60"));
        assertThat(sum(split.get(0))).isEqualByComparingTo("6.99");
        assertThat(sum(split.get(1))).isEqualByComparingTo("3.01");
        assertThat(split.get(0).get(0).add(split.get(1).get(0))).isEqualByComparingTo("8.00");
        assertThat(split.get(0).get(1).add(split.get(1).get(1))).isEqualByComparingTo("2.00");
    }

    @Test
    void splitWithOneDiscountGivesEachRateItsDiscount() {
        List<List<BigDecimal>> split = SaleService.splitDiscounts(bds("10.00"), bds("8.00", "2.00"));
        assertThat(split).hasSize(1);
        assertThat(split.get(0)).usingElementComparator(BigDecimal::compareTo).containsExactly(bd("8.00"), bd("2.00"));
    }

    @Test
    void grandTotalOffByOneCentIsRejected() {
        SaleService.Plan plan = twoRatesPlan();
        plan.grandTotal = bd("416.56");
        assertThatThrownBy(() -> service.validateAmounts(plan))
                .isInstanceOf(ModelException.class)
                .hasMessageContaining("no cierran")
                .hasMessageContaining("invoice.grandtotal");
    }

    @Test
    void perceptionsMustAddUpToPerceptionAmount() {
        SaleService.Plan plan = twoRatesPlan();
        plan.perceptionAmount = bd("10.21");
        plan.grandTotal = bd("416.56");
        assertThatThrownBy(() -> service.validateAmounts(plan))
                .isInstanceOf(ModelException.class)
                .hasMessageContaining("invoice.perceptionamount");
    }

    @Test
    void anIvaWithoutLinesIsRejected() {
        SaleService.Plan plan = twoRatesPlan();
        // Las tres lineas pasan al 21 %; el 10,5 % queda sin lineas
        plan.lines.get(2).taxID = IVA21;
        assertThatThrownBy(() -> service.validateAmounts(plan))
                .isInstanceOf(ModelException.class)
                .hasMessageContaining("no corresponde a ninguna linea");
    }

    @Test
    void aRateCannotEndAboveTheNetOfItsLines() throws ModelException {
        // Los totales cierran (neto 340,00 = 300,00 + 40,00 y 349,99 - 9,99 = 340,00), pero el 21 % tendria un
        // descuento negativo: su base (300,00) es mayor que el neto de sus lineas (299,99)
        SaleService.Plan plan = twoRatesPlan();
        plan.totalDiscount = bd("9.99");
        plan.taxes.put(IVA21, tax(IVA21, "300.00", "63.00", false));
        plan.taxes.put(IVA105, tax(IVA105, "40.00", "4.20", false));
        plan.taxes.remove(PERCEPTION);
        plan.netAmount = bd("340.00");
        plan.taxAmount = bd("67.20");
        plan.perceptionAmount = bd("0.00");
        plan.grandTotal = bd("407.20");
        service.validateAmounts(plan);
        assertThatThrownBy(() -> service.allocateDocumentDiscount(plan))
                .isInstanceOf(ModelException.class)
                .hasMessageContaining("no cierra con el neto de sus lineas");
    }

    @Test
    void ratesCannotMoveBaseBetweenThemWithoutAHeaderDiscount() throws ModelException {
        // Sin descuentos de cabecera, el neto total cierra pero el 21 % le pasa 0,99 de base al 10,5 %
        SaleService.Plan plan = twoRatesPlan();
        plan.totalDiscount = bd("0.00");
        plan.taxes.put(IVA21, tax(IVA21, "299.00", "62.79", false));
        plan.taxes.put(IVA105, tax(IVA105, "50.99", "5.35", false));
        plan.taxes.remove(PERCEPTION);
        plan.netAmount = bd("349.99");
        plan.taxAmount = bd("68.14");
        plan.perceptionAmount = bd("0.00");
        plan.grandTotal = bd("418.13");
        service.validateAmounts(plan);
        assertThatThrownBy(() -> service.allocateDocumentDiscount(plan))
                .isInstanceOf(ModelException.class)
                .hasMessageContaining("no tiene descuentos de cabecera");
    }

    // =====================================================================================================
    // Utilitarios
    // =====================================================================================================

    private static SaleService.LinePlan line(int taxID, String net) {
        SaleService.LinePlan lp = new SaleService.LinePlan();
        lp.taxID = taxID;
        lp.lineNet = bd(net);
        return lp;
    }

    private static SaleService.TaxPlan tax(int taxID, String base, String amount, boolean perception) {
        SaleService.TaxPlan tp = new SaleService.TaxPlan();
        tp.taxID = taxID;
        tp.name = "C_Tax_ID=" + taxID;
        tp.base = bd(base);
        tp.amount = bd(amount);
        tp.perception = perception;
        return tp;
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static List<BigDecimal> bds(String... values) {
        List<BigDecimal> list = new ArrayList<>();
        for (String v : values)
            list.add(bd(v));
        return list;
    }

    private static BigDecimal sum(List<BigDecimal> values) {
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal v : values)
            total = total.add(v);
        return total;
    }
}
