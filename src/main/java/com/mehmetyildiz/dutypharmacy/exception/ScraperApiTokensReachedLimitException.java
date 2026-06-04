package com.mehmetyildiz.dutypharmacy.exception;

public class ScraperApiTokensReachedLimitException extends RuntimeException {

    public ScraperApiTokensReachedLimitException(String message) {
        super(message);
    }
}
