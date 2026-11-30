
# Classe de Modelo



## Produto


```java
package models;

public class Produto {

    private int id;
    private String codigo;
    private String nome;
    private String conteudo;
    private String marca;
    private String unidadeMedida;

	    public Produto(int id, String codigo, String nome, String conteudo, String marca, String unidadeMedida) {
        this.id = id;
        this.codigo = codigo;
        this.nome = nome;
        this.conteudo = conteudo;
        this.marca = marca;
        this.unidadeMedida = unidadeMedida;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }
    
    public String getConteudo(){
        return this.conteudo;
    }
    
    public void setConteudo(String conteudo){
        this.conteudo = conteudo;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getUnidadeMedida() {
        return unidadeMedida;
    }

    public void setUnidadeMedida(String unidadeMedida) {
        this.unidadeMedida = unidadeMedida;
    }
    
    
    // Métodos da Classe Produto
    
    public void validarCodigo(){
        
        /*
        O método matches verifica se uma String corresponde a uma expressão regular, no caso
        esse método garante que o código tenha obrigatoriamente 8 ou 13 digitos, se não tiver ele lança uma exceção.
        */
        if (codigo == null || !codigo.matches("\\d{8}|\\d{13}")){
            throw new IllegalArgumentException("O código deve ter 8 ou 13 dígitos numéricos.");
        }
        
        int soma = 0;
        int peso = 3;
        
        for (int i = codigo.length() - 2; i >= 0; i--){
            soma += Character.getNumericValue(codigo.charAt(i)) * peso;
            peso = (peso == 3) ? 1 : 3;
        }
        
        int digitoCorreto = (10 - (soma % 10)) % 10;
        int digitoInformado = Character.getNumericValue(codigo.charAt(codigo.length() - 1));
        
        if (digitoCorreto != digitoInformado){
            throw new IllegalArgumentException("Dígito verificador do código inválido.");
        }
    }
}

```




## Lote


```java
package models;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Lote {

    private int id;
    private LocalDate dataValidade;
    private BigDecimal quantidadeInicial;
    private BigDecimal saldoAtual;
    private Produto produto;
    private Doacao doacao;

    public Lote(int id, LocalDate dataValidade, BigDecimal quantidadeInicial, Produto produto) {
        this.id = id;
        this.dataValidade = dataValidade;
        this.quantidadeInicial = quantidadeInicial;
        this.saldoAtual = quantidadeInicial; 
        this.produto = produto;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDate getDataValidade() {
        return dataValidade;
    }

    public void setDataValidade(LocalDate dataValidade) {
        this.dataValidade = dataValidade;
    }

    public BigDecimal getQuantidadeInicial() {
        return quantidadeInicial;
    }

    public void setQuantidadeInicial(BigDecimal quantidadeInicial) {
        this.quantidadeInicial = quantidadeInicial;
    }

    public BigDecimal getSaldoAtual() {
        return saldoAtual;
    }

    public void setSaldoAtual(BigDecimal saldoAtual) {
        this.saldoAtual = saldoAtual;
    }

    public Produto getProduto() {
        return produto;
    }

    public void setProduto(Produto produto) {
        this.produto = produto;
    }
    
    
    // Métodos da Classe Lote
    
    public boolean estaVencido() {
        return dataValidade.isBefore(LocalDate.now());
    }
    
    public boolean estaDisponivel() {
        return saldoAtual.compareTo(BigDecimal.ZERO) > 0 && !estaVencido();
    }
    
    
    public void baixarQuantidade(BigDecimal quantidade) {
        if (quantidade == null || quantidade.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quantidade deve ser maior que zero.");
        }
        if (quantidade.compareTo(saldoAtual) > 0) {
            throw new IllegalArgumentException("Quantidade maior que o saldo do lote.");
        }
        saldoAtual = saldoAtual.subtract(quantidade);
    }
    
    public long diasParaVencer() {
        return ChronoUnit.DAYS.between(LocalDate.now(), dataValidade);
    }
    
}
```



## Doação

```java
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

```



## Distribuição


```java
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

```




## ItemDistribuição

```java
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

```


## Descarte


```java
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

```


## ItemDescarte


```java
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
public class ItemDescarte {
    
    // Atributos
    
    private int id;
    private BigDecimal quantidade;
    private Lote lote;
    
    // Construtor
    
    public ItemDescarte(int id, BigDecimal quantidade, Lote lote){
        this.id = id;
        this.quantidade = quantidade;
        this.lote = lote;
    }
    
    // Métodos Gettters e Setters
    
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
        lote.baixarQuantidade(quantidade);
    }
    
}

```































