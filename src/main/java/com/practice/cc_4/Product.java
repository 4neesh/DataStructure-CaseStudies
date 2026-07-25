package com.practice.cc_4;

import java.util.Objects;

public class Product {

    private String instrument;
    private Field field;

    public Product(String instrument, Field field) {
        this.instrument = instrument;
        this.field = field;
    }

    public String getInstrument() {
        return instrument;
    }

    public Field getField() {
        return field;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Product product = (Product) o;
        return Objects.equals(instrument, product.instrument) && field == product.field;
    }

    @Override
    public int hashCode() {
        return Objects.hash(instrument, field);
    }
}
