package br.com.cesbank.cesbank.dominio.credito.propostacredito.spi;

public interface IParametrosCredito {
  br.com.cesbank.cesbank.dominio.credito.propostacredito.PoliticaCredito vigente(String cliente);
}
