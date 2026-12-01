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

        // Código interno (INT-0001), de item sem código de barras: não tem dígito verificador
        if (codigo != null && codigo.matches("INT-\\d{4,}")){
            return;
        }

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
