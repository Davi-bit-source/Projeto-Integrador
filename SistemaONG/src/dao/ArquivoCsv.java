/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import java.util.List;
import java.util.Map;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;


/**
 *
 * @author davit
 */
public final class ArquivoCsv {
    
    // Nomes dos arquivos
    
    public static final String PRODUTOS = "produtos.csv";
    public static final String DOACOES = "doacoes.csv";
    public static final String LOTES = "lotes.csv";
    public static final String DISTRIBUICOES = "distribuicoes.csv";
    public static final String ITENS_DISTRIBUICAO = "itens_distribuicao.csv";
    public static final String DESCARTES = "descartes.csv";
    public static final String ITENS_DESCARTE = "itens_descarte.csv";
    // Códigos internos já usados, para nunca repetir um deles (RN04)
    public static final String CODIGOS_INTERNOS = "codigos_internos.csv";
    
    // Carga inicial de produtos (única que vai para o repositório)
    public static final String PRODUTOS_SEED = "produtos_seed.csv";

    public static final String SEPARADOR = ";";

    // Relativa à pasta onde o programa é executado (a raiz do projeto, SistemaONG)
    private static final Path PASTA = Paths.get("data");

    // Cabeçalho de cada arquivo (define também o número de colunas esperado)
    private static final Map<String, String> CABECALHOS = new LinkedHashMap<>();

    static {
        CABECALHOS.put(PRODUTOS, "id;codigo;nome;conteudo;marca;unidadeMedida");
        CABECALHOS.put(DOACOES, "id;dataRecebimento");
        CABECALHOS.put(LOTES, "id;idProduto;idDoacao;dataValidade;quantidadeInicial;saldoAtual");
        CABECALHOS.put(DISTRIBUICOES, "id;dataDistribuicao");
        CABECALHOS.put(ITENS_DISTRIBUICAO, "id;idDistribuicao;idLote;quantidade");
        CABECALHOS.put(DESCARTES, "id;dataDescarte;motivo");
        CABECALHOS.put(ITENS_DESCARTE, "id;idDescarte;idLote;quantidade");
        CABECALHOS.put(CODIGOS_INTERNOS, "numero");
    }

    private ArquivoCsv() {
        // Classe utilitária: não deve ser instanciada
    }

    /**
     * Garante que a pasta "data" e todos os arquivos existam.
     * - Se produtos.csv não existir, ele é criado a partir do produtos_seed.csv.
     * - Os demais arquivos que não existirem são criados só com o cabeçalho.
     * Arquivos que já existem nunca são alterados.
     */
    public static void inicializar() {
        try {
            Files.createDirectories(PASTA);

            for (Map.Entry<String, String> entrada : CABECALHOS.entrySet()) {
                Path arquivo = PASTA.resolve(entrada.getKey());
                if (Files.exists(arquivo)) {
                    continue;
                }

                Path seed = PASTA.resolve(PRODUTOS_SEED);
                if (entrada.getKey().equals(PRODUTOS) && Files.exists(seed)) {
                    Files.copy(seed, arquivo);
                } else {
                    Files.write(arquivo, List.of(entrada.getValue()), StandardCharsets.UTF_8);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível preparar a pasta de dados.", e);
        }
    }

    /**
     * Lê um arquivo e devolve uma lista com um vetor de campos por linha de dados.
     * O cabeçalho e as linhas em branco são ignorados. Campos vazios viram "".
     */
    public static List<String[]> ler(String nomeArquivo) {
        inicializar();
        int colunas = colunasEsperadas(nomeArquivo);

        List<String> linhas;
        try {
            linhas = Files.readAllLines(PASTA.resolve(nomeArquivo), StandardCharsets.UTF_8);
        } catch (MalformedInputException e) {
            throw new UncheckedIOException("O arquivo " + nomeArquivo
                    + " não está em UTF-8. Reabra e salve com a codificação UTF-8.", e);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler o arquivo " + nomeArquivo + ".", e);
        }

        List<String[]> registros = new ArrayList<>();

        // Começa em 1 para pular o cabeçalho
        for (int i = 1; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.isBlank()) {
                continue;
            }

            // O -1 mantém os campos vazios do final da linha
            String[] campos = linha.split(SEPARADOR, -1);
            if (campos.length != colunas) {
                throw new IllegalStateException("Linha " + (i + 1) + " de " + nomeArquivo
                        + " tem " + campos.length + " colunas, mas eram esperadas " + colunas + ".");
            }
            registros.add(campos);
        }
        return registros;
    }

    /**
     * Reescreve o arquivo inteiro com o cabeçalho e os registros recebidos.
     * Primeiro grava um arquivo temporário e só depois troca pelo original, assim
     * um erro no meio da gravação não deixa o arquivo pela metade.
     */
    public static void gravar(String nomeArquivo, List<String[]> registros) {
        inicializar();
        int colunas = colunasEsperadas(nomeArquivo);

        List<String> linhas = new ArrayList<>();
        linhas.add(CABECALHOS.get(nomeArquivo));

        for (String[] campos : registros) {
            if (campos.length != colunas) {
                throw new IllegalArgumentException("O registro tem " + campos.length
                        + " campos, mas " + nomeArquivo + " exige " + colunas + ".");
            }

            String[] limpos = new String[campos.length];
            for (int i = 0; i < campos.length; i++) {
                limpos[i] = campos[i] == null ? "" : campos[i];
                validarCampo(limpos[i]);
            }
            linhas.add(String.join(SEPARADOR, limpos));
        }

        Path arquivo = PASTA.resolve(nomeArquivo);
        Path temporario = PASTA.resolve(nomeArquivo + ".tmp");
        try {
            Files.write(temporario, linhas, StandardCharsets.UTF_8);
            Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível gravar o arquivo " + nomeArquivo + ".", e);
        }
    }

    /**
     * Rejeita valores que quebrariam o formato do arquivo: o separador ";" e
     * quebras de linha. Deve ser chamado também antes de cadastrar pela tela.
     */
    public static void validarCampo(String valor) {
        if (valor != null && (valor.contains(SEPARADOR) || valor.contains("\n") || valor.contains("\r"))) {
            throw new IllegalArgumentException("O texto não pode conter ponto e vírgula (;) nem quebra de linha.");
        }
    }

    /**
     * Próximo id livre: o maior id da primeira coluna + 1 (ou 1, se não houver registros).
     */
    public static int proximoId(List<String[]> registros) {
        int maior = 0;
        for (String[] campos : registros) {
            maior = Math.max(maior, Integer.parseInt(campos[0]));
        }
        return maior + 1;
    }

    private static int colunasEsperadas(String nomeArquivo) {
        String cabecalho = CABECALHOS.get(nomeArquivo);
        if (cabecalho == null) {
            throw new IllegalArgumentException("Arquivo CSV desconhecido: " + nomeArquivo);
        }
        return cabecalho.split(SEPARADOR).length;
    }
    
}
