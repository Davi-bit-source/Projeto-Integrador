/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package models;

import java.math.BigDecimal;

/**
 *
 * @author davit
 */
public class ResumoProduto {
    
    // Atributos

    private final Produto produto;
    private BigDecimal quantidadeTotal;

    // Construtor

    public ResumoProduto(Produto produto) {
        this.produto = produto;
        this.quantidadeTotal = BigDecimal.ZERO;
    }

    // Métodos

    /** Soma uma quantidade ao total do produto. */
    public void somar(BigDecimal quantidade) {
        quantidadeTotal = quantidadeTotal.add(quantidade);
    }

    // Getters

    public Produto getProduto() {
        return produto;
    }

    public BigDecimal getQuantidadeTotal() {
        return quantidadeTotal;
    }
    
}
