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
public class Distribuicao {
    
    // Atributos
    
    private int id;
    private LocalDate dataDistribuicao;
    private List<ItemDistribuicao> itens;
    
    // Construtor
    
    public Distribuicao(int id, LocalDate dataDistribuicao){
        this.id = id;
        this.dataDistribuicao = dataDistribuicao;
        this.itens = new ArrayList<>();
    }
    
    // Métodos getters e setters
    
    public int getId(){
        return this.id;
    }
    
    public void setId(int id){
        this.id = id;
    }
    
    public LocalDate getDataDistribuicao(){
        return this.dataDistribuicao;
    }
    
    public void setDataDistribuicao(LocalDate dataDistribuicao){
        this.dataDistribuicao = dataDistribuicao;
    }
    
    public List<ItemDistribuicao> getItens(){
        return this.itens;
    }
    
    public void setItens(List<ItemDistribuicao> itens){
        this.itens = new ArrayList<>(itens);
    }
    
    // Métodos adicionais
    
    public void adicionarItem(ItemDistribuicao item){
        if (item == null){
            throw new IllegalArgumentException("Item não pode ser nulo");
        }
        itens.add(item); // Adiciona o novo item ao final da lista
    }
    
    public void efetivar(){
        if (itens.isEmpty()){
            throw new IllegalStateException("Distribuição sem itens!");
        }
        
        Map<Lote, BigDecimal> totalPorLote = new HashMap<>();
        for(ItemDistribuicao item: itens){
            totalPorLote.merge(item.getLote(), item.getQuantidade(), BigDecimal::add);
        }
        for (Map.Entry<Lote, BigDecimal> entrada: totalPorLote.entrySet()){
            Lote lote = entrada.getKey();
            if (lote.estaVencido()){
                throw new IllegalStateException("Lote " + lote.getId() + " está vencido.");
            }
            if (entrada.getValue().compareTo(lote.getSaldoAtual()) > 0){
                throw new IllegalStateException("Saldo insuficiente no lote " + lote.getId() + ".");
            }
        }
        
        for (ItemDistribuicao item: itens){
            item.efetivar();
        }
    }
    
    public BigDecimal getQuantidadeTotal(){
        BigDecimal total = BigDecimal.ZERO;
        for (ItemDistribuicao item: itens){
            total = total.add(item.getQuantidade());
        }
        return total; 
    }
    
}
