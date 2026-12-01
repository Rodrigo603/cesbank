package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TitularContaChavePix;

public interface IContaChavesPixConsulta {
  TitularContaChavePix consultar(String cliente, String conta);
}