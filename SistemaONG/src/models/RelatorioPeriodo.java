/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package models;

import java.text.Collator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 *
 * @author davit
 */
public class RelatorioPeriodo {
    
    // Atributos

    private final LocalDate dataInicio;
    private final LocalDate dataFim;
    private int totalRegistros;
    private final List<ResumoProduto> linhas;

    // Construtor

    public RelatorioPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        validarPeriodo(dataInicio, dataFim);
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.totalRegistros = 0;
        this.linhas = new ArrayList<>();
    }

    // Métodos

    /** Confere o período informado pelo usuário (RN12). */
    public static void validarPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio == null) {
            throw new IllegalArgumentException("Informe a data inicial do período.");
        }
        if (dataFim == null) {
            throw new IllegalArgumentException("Informe a data final do período.");
        }
        if (dataInicio.isAfter(dataFim)) {
            throw new IllegalArgumentException("A data inicial não pode ser depois da data final.");
        }
    }

    /** Diz se a data está dentro do período, contando o primeiro e o último dia. */
    public boolean contem(LocalDate data) {
        return !data.isBefore(dataInicio) && !data.isAfter(dataFim);
    }

    /** Conta mais um registro (uma distribuição ou uma doação) do período. */
    public void contarRegistro() {
        totalRegistros++;
    }

    /** Guarda as linhas do relatório, em ordem alfabética pelo nome do produto. */
    public void definirLinhas(Collection<ResumoProduto> resumos) {
        Collator ordem = Collator.getInstance(Locale.forLanguageTag("pt-BR"));

        linhas.clear();
        linhas.addAll(resumos);
        linhas.sort(Comparator.comparing(resumo -> resumo.getProduto().getNome(), ordem));
    }

    // Getters

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public int getTotalRegistros() {
        return totalRegistros;
    }

    /** Quantos produtos diferentes aparecem no período. */
    public int getTotalProdutos() {
        return linhas.size();
    }

    public List<ResumoProduto> getLinhas() {
        return new ArrayList<>(linhas);
    }
    
}
