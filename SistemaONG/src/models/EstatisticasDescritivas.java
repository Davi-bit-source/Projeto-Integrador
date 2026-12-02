/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package models;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 *
 * @author davit
 */
public class EstatisticasDescritivas {
    
    // Atributos

    private final int quantidade;
    private final BigDecimal total;
    private final BigDecimal media;
    private final BigDecimal mediana;
    private final BigDecimal minimo;
    private final BigDecimal maximo;

    // Construtor

    public EstatisticasDescritivas(List<BigDecimal> valores) {
        List<BigDecimal> ordenados;
        BigDecimal soma = BigDecimal.ZERO;
        int meio;

        if (valores == null || valores.isEmpty()) {
            throw new IllegalArgumentException("Não há registros para calcular as estatísticas.");
        }

        ordenados = new ArrayList<>(valores);
        Collections.sort(ordenados);
        for (BigDecimal valor : ordenados) {
            soma = soma.add(valor);
        }

        quantidade = ordenados.size();
        total = soma;
        media = soma.divide(BigDecimal.valueOf(quantidade), 2, RoundingMode.HALF_UP);
        minimo = ordenados.get(0);
        maximo = ordenados.get(quantidade - 1);

        // Com quantidade par, a mediana é a média dos dois valores do meio
        meio = quantidade / 2;
        if (quantidade % 2 == 1) {
            mediana = ordenados.get(meio);
        } else {
            mediana = ordenados.get(meio - 1).add(ordenados.get(meio)).divide(BigDecimal.valueOf(2));
        }
    }

    // Getters

    public int getQuantidade() {
        return quantidade;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public BigDecimal getMedia() {
        return media;
    }

    public BigDecimal getMediana() {
        return mediana;
    }

    public BigDecimal getMinimo() {
        return minimo;
    }

    public BigDecimal getMaximo() {
        return maximo;
    }
    
}
