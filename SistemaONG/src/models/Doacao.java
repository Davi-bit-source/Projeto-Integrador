/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author davit
 */
public class Doacao {
    
    // Atributos
    
    private int id;
    private LocalDate dataRecebimento;
    private List<Lote> lotes;
    
    // Construtor
    
    public Doacao(int id, LocalDate dataRecebimento){
        this.id = id;
        this.dataRecebimento = dataRecebimento;
        this.lotes = new ArrayList<>();
    }
    
    // Métodos getters e Setters
    
    public int getId(){
        return this.id;
    }
    
    public void setId(int id){
        this.id = id;
    }
    
    public LocalDate getDataRecebimento(){
        return this.dataRecebimento;
    }
    
    public void setDataRecebimento(LocalDate dataRecebimento){
        this.dataRecebimento = dataRecebimento;
    }
    
    public List<Lote> getLotes(){
        return this.lotes;
    }
    
    public void setLotes(List<Lote> lotes){
        this.lotes = new ArrayList<>(lotes);
    }
    
    // Método adicionarLote
    
    public void adicionarLote(Lote lote){
        
        if (lote == null){
            throw new IllegalArgumentException("Lote não pode ser nulo!");
        }
        lotes.add(lote); // Lote adicionado ao final da Lista de Lotes
        lote.setDoacao(this);
    }
}
