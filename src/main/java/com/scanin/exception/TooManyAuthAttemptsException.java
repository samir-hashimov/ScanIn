package com.scanin.exception;

public class TooManyAuthAttemptsException extends RuntimeException {
    public TooManyAuthAttemptsException() {
        super("Çox sayda uğursuz cəhd oldu. 15 dəqiqə sonra yenidən yoxlayın.");
    }
}
