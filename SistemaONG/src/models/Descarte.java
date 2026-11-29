/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package models;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author davit
 */
public class Descarte {
    
    // Atributos
    
    private int id;
    private LocalDate dataDescarte;
    private String motivo;
    private List<ItemDescarte> itens;
    
    // Construtor
    
    public Descarte(int id, LocalDate dataDescarte, String motivo){
        this.id = id;
        this.dataDescarte = dataDescarte;
        this.motivo = motivo;
        this.itens = new ArrayList<>();
    }
    
    // Métodos Getters e Setters
    
    public int getId(){
        return this.id;
    }
    
    public void setId(int id){
        this.id = id;
    }
    
    public LocalDate getDataDescarte(){
        return this.dataDescarte;
    }
    
    public void setDataDescarte(LocalDate dataDescarte){
        this.dataDescarte = dataDescarte;
    }
    
    public String getMotivo(){
        return this.motivo;
    }
    
    public void setMotivo(String motivo){
        this.motivo = motivo;
    }
    
    public List<ItemDescarte> getItens(){
        return this.itens;
    }
    
    public void setItens(List<ItemDescarte> itens){
        this.itens = new ArrayList<>(itens);
    }
    
    // Métodos adicionais
    
    public void adicionarItem(ItemDescarte item){
        if (item == null){
            throw new IllegalArgumentException("Item não pode ser nulo");
        }
        itens.add(item); // Adiciona o novo item ao final da lista
    }
    
    public void efetivar(){
        if (itens.isEmpty()){
            throw new IllegalStateException("Descarte sem itens!");
        }
        
        Map<Lote, BigDecimal> totalPorLote = new HashMap<>();
        for(ItemDescarte item: itens){
            totalPorLote.merge(item.getLote(), item.getQuantidade(), BigDecimal::add);
        }
        for (Map.Entry<Lote, BigDecimal> entrada: totalPorLote.entrySet()){
            Lote lote = entrada.getKey();
            if (entrada.getValue().compareTo(lote.getSaldoAtual()) > 0){
                throw new IllegalStateException("Saldo insuficiente no lote " + lote.getId() + ".");
            }
        }
        
        for (ItemDescarte item: itens){
            item.efetivar();
        }
    }
    
    public BigDecimal getQuantidadeTotal(){
        BigDecimal total = BigDecimal.ZERO;
        for (ItemDescarte item: itens){
            total = total.add(item.getQuantidade());
        }
        return total;
    }
    
}
