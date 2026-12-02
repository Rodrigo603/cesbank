package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi;

public interface IRegularidadeCadastralChavesPix {
  boolean documentoRegular(String tipo, String documento);
  boolean nomeCompativel(String documento, String nome);
}