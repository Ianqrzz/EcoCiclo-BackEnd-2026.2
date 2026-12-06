package br.com.ifba.ecociclo.infraestructure.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TelefoneValidator implements ConstraintValidator<Telefone, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        if (valor == null || valor.isBlank()) {
            return true;
        }
        if (!valor.matches("[0-9()\\s-]+")) {
            return false;
        }
        int digitos = valor.replaceAll("\\D", "").length();
        return digitos == 10 || digitos == 11;
    }

    /** Mantém só os dígitos; vazio vira {@code null}. */
    public static String normalizar(String telefone) {
        if (telefone == null) {
            return null;
        }
        String digitos = telefone.replaceAll("\\D", "");
        return digitos.isEmpty() ? null : digitos;
    }
}
