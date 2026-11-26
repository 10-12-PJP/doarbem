package br.com.doarbem.validation;

public final class DocumentoValidator {

    private DocumentoValidator() {
    }

    public static boolean validar(String documento) {
        if (documento == null) {
            return false;
        }

        if (documento.matches("\\d{11}")) {
            return validarCpf(documento);
        }

        if (documento.matches("[A-Z0-9]{12}\\d{2}")) {
            return validarCnpj(documento);
        }

        return false;
    }

    private static boolean validarCpf(String cpf) {
        if (cpf.matches("(\\d)\\1{10}")) {
            return false;
        }

        int soma = 0;

        for (int i = 0; i < 9; i++) {
            soma += (cpf.charAt(i) - '0') * (10 - i);
        }

        int resto = (soma * 10) % 11;
        int digito1 = resto == 10 ? 0 : resto;

        if (digito1 != cpf.charAt(9) - '0') {
            return false;
        }

        soma = 0;

        for (int i = 0; i < 10; i++) {
            soma += (cpf.charAt(i) - '0') * (11 - i);
        }

        resto = (soma * 10) % 11;
        int digito2 = resto == 10 ? 0 : resto;

        return digito2 == cpf.charAt(10) - '0';
    }

     private static boolean validarCnpj(String cnpj) {
        if (!cnpj.matches("[A-Z0-9]{12}\\d{2}")) {
            return false;
        }

        // Mantém a rejeição a CNPJs numéricos com todos os dígitos iguais.
        if (cnpj.matches("(\\d)\\1{13}")) {
            return false;
        }

        int[] pesosPrimeiroDigito = {
            5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2
        };

        int[] pesosSegundoDigito = {
            6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2
        };

        int primeiroDigito = calcularDigito(
            cnpj.substring(0, 12),
            pesosPrimeiroDigito
        );

        if (primeiroDigito != cnpj.charAt(12) - '0') {
            return false;
        }

        int segundoDigito = calcularDigito(
            cnpj.substring(0, 13),
            pesosSegundoDigito
        );

        return segundoDigito == cnpj.charAt(13) - '0';
    }

    private static int calcularDigito(String caracteres, int[] pesos) {
        int soma = 0;

        for (int i = 0; i < caracteres.length(); i++) {
            soma += converterCaractereParaValor(caracteres.charAt(i)) * pesos[i];
        }

        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

     //Regra oficial: valor ASCII menos 48.
    private static int converterCaractereParaValor(char caractere) {
        return caractere - '0';
    }
}