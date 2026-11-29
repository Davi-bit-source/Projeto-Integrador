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
public class ItemDistribuicao {
    
    // Atributos
    
    private int id;
    private BigDecimal quantidade;
    private Lote lote;
    
    // Construtor
    
    public ItemDistribuicao(int id, BigDecimal quantidade, Lote lote){
        this.id = id;
        this.quantidade = quantidade;
        this.lote = lote;
    }
    
    // Métodos Getters e Setters
    
    public int getId(){
        return this.id;
    }
    
    public void setId(int id){
        this.id = id;
    }
    
    public BigDecimal getQuantidade(){
        return this.quantidade;
    }
    
    public void setQuantidade(BigDecimal quantidade){
        this.quantidade = quantidade;
    }
    
    public Lote getLote(){
        return this.lote;
    }
    
    public void setLote(Lote lote){
        this.lote = lote;
    }
    
    // Métodos adicionais
    
    public void efetivar(){
        if(lote.estaVencido()){
            throw new IllegalStateException("Lote vencido não pode ser distribuido!");
        }
        lote.baixarQuantidade(quantidade);
    }
}
