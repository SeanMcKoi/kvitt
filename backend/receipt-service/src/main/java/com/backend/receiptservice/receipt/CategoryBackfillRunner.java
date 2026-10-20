package com.backend.receiptservice.receipt;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "kvitt.backfill.categories", havingValue = "true")
public class CategoryBackfillRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CategoryBackfillRunner.class);

    private final CategoryBackfillService backfillService;

    public CategoryBackfillRunner(CategoryBackfillService backfillService) {
        this.backfillService = backfillService;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.warn("kvitt.backfill.categories is ON: updating stored item categories");
        backfillService.backfill();
    }
}
