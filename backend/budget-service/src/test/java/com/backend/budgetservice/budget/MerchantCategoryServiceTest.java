package com.backend.budgetservice.budget;

import com.backend.budgetservice.budget.MerchantCategoryService.MerchantCategory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class MerchantCategoryServiceTest {

    private static final MerchantCategoryService merchants = new MerchantCategoryService();

    @ParameterizedTest
    @CsvSource({
            "KIWI, GROCERIES, SUPERMARKET",
            "REMA 1000, GROCERIES, SUPERMARKET",
            "Coop Extra, GROCERIES, SUPERMARKET",
            "MENY, GROCERIES, SUPERMARKET",
            "Coop Obs, GROCERIES, SUPERMARKET",
            "Bunnpris, GROCERIES, SUPERMARKET",
            "Spar, GROCERIES, SUPERMARKET",
            "Narvesen, GROCERIES, CONVENIENCE_STORE",
            "Vinmonopolet, ALCOHOL, LIQUOR_STORE"
    })
    void everyDemoSeedStoreHasACategory(String store, String category, String subcategory) {
        assertThat(merchants.findCategory(store)).contains(new MerchantCategory(category, subcategory));
    }

    @ParameterizedTest
    @CsvSource({
            "rema 1000 grünerløkka, GROCERIES",
            "REMA1000, GROCERIES",
            "  kiwi   512 solli , GROCERIES",
            "POLET, ALCOHOL"
    })
    void storeNamesFromReceiptsMatchByPrefixAliasAndIgnoringCaseAndAccents(String store, String category) {
        assertThat(merchants.findCategory(store)).map(MerchantCategory::category).contains(category);
    }

    @ParameterizedTest
    @CsvSource({
            "Coop Obs Bygg Lillestrøm, HOME",
            "OBS BYGG, HOME",
            "Coop Byggmix, HOME",
            "Extra Leker, CHILDREN",
            "Coop Obs Lillestrøm, GROCERIES",
            "Coop Prix, GROCERIES"
    })
    void theMostSpecificMerchantWins(String store, String category) {
        assertThat(merchants.findCategory(store)).map(MerchantCategory::category).contains(category);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "KIWIBUTIKKEN", "Ukjent Butikk AS"})
    void unknownStoresHaveNoCategory(String store) {
        assertThat(merchants.findCategory(store)).isEmpty();
    }
}
