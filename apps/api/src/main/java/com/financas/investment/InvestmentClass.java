package com.financas.investment;

public enum InvestmentClass {
    FIXED_INCOME("Renda Fixa"),
    STOCKS("Ações"),
    REAL_ESTATE("FIIs"),
    CRYPTO("Cripto"),
    RESERVE("Reserva"),
    OTHER("Outros");

    private final String labelPtBr;

    InvestmentClass(String labelPtBr) {
        this.labelPtBr = labelPtBr;
    }

    public String getLabelPtBr() {
        return labelPtBr;
    }
}
