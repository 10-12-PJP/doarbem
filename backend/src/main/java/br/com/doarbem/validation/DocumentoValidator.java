package br.com.doarbem.validation;

public final class DocumentoValidator {

    private DocumentoValidator() {
    }

    public static boolean validar(String documento) {
        if (documento == null) {
            return false;
        }

        if (documento.length() == 11) {
            return validarCpf(documento);
        }

        if (documento.length() == 14) {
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
        if (cnpj.matches("(\\d)\\1{13}")) {
            return false;
        }

        int[] pesos1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int[] pesos2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

        int soma = 0;

        for (int i = 0; i < 12; i++) {
            soma += (cnpj.charAt(i) - '0') * pesos1[i];
        }

        int resto = soma % 11;
        int digito1 = resto < 2 ? 0 : 11 - resto;

        if (digito1 != cnpj.charAt(12) - '0') {
            return false;
        }

        soma = 0;

        for (int i = 0; i < 13; i++) {
            soma += (cnpj.charAt(i) - '0') * pesos2[i];
        }

        resto = soma % 11;
        int digito2 = resto < 2 ? 0 : 11 - resto;

        return digito2 == cnpj.charAt(13) - '0';
    }
}