package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import java.util.Objects;

public final class CodificadorCelulaCsvSeguro extends CodificadorCelulaCsvDecorador {
  public CodificadorCelulaCsvSeguro(ICodificadorCelulaCsv envolvido) {
    super(envolvido);
  }

  @Override
  public String codificar(String texto) {
    var inicio = Objects.requireNonNull(texto).stripLeading();
    // Todos os campos numéricos gerados são não negativos; entradas textuais não viram fórmulas.
    if ((!inicio.isEmpty() && "=+-@".indexOf(inicio.charAt(0)) >= 0)
        || texto.startsWith("\t")
        || texto.startsWith("\r")) {
      texto = "'" + texto;
    }

    return super.codificar(texto);
  }
}
