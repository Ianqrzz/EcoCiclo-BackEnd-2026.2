package br.com.ifba.ecociclo.modulos.usuario.dto.request;

/**
 * Regras do telefone: 10 ou 11 dígitos (DDD + número). Aceita máscara
 * como "(74) 99999-9999"; o service salva só os dígitos.
 */
public final class TelefoneRegras {

    /** 10 ou 11 dígitos, permitindo espaços, parênteses, hífen e ponto entre eles. */
    public static final String REGEX = "^[\\s().-]*(\\d[\\s().-]*){10,11}$";

    public static final String MENSAGEM = "O telefone deve ter 10 ou 11 dígitos.";

    private TelefoneRegras() {
    }

    /** Remove tudo que não for dígito. Retorna null para null. */
    public static String normalizar(String telefone) {
        return telefone == null ? null : telefone.replaceAll("\\D", "");
    }
}
