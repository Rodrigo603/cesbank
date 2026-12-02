package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

public enum TipoRentabilidade {
  PREFIXADO(new RentabilidadePrefixada()),
  POS_FIXADO_CDI(new RentabilidadePosFixadaCdi()),
  HIBRIDO_IPCA(new RentabilidadeHibridaIpca());

  private final EstrategiaRentabilidade estrategia;

  TipoRentabilidade(EstrategiaRentabilidade estrategia) {
    this.estrategia = estrategia;
  }

  public EstrategiaRentabilidade estrategia() {
    return estrategia;
  }
}
