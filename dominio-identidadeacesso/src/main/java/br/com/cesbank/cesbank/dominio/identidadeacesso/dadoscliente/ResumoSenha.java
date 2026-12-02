package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import java.util.Objects;

public record ResumoSenha(String resumo, String sal) {
  public ResumoSenha {
    Objects.requireNonNull(resumo);
    Objects.requireNonNull(sal);
  }
}
