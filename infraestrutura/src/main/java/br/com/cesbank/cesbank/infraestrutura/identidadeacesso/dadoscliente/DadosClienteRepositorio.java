package br.com.cesbank.cesbank.infraestrutura.identidadeacesso.dadoscliente;

import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.*;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.spi.IDadosClienteRepositorio;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import jakarta.persistence.EntityManager;
import java.util.*;

public final class DadosClienteRepositorio extends AgregadoRepositorioAbstrato<DadosClienteIdentificador, DadosCliente, Long, DadosClienteJpa> implements IDadosClienteRepositorio {
  private final IDadosClienteRepositorioJpa jpa; private final EntityManager em;
  public DadosClienteRepositorio(IDadosClienteRepositorioJpa jpa, EntityManager em){super(jpa,DadosClienteServico.IDENTIFICADOR_INEXISTENTE_MODELO);this.jpa=Objects.requireNonNull(jpa);this.em=Objects.requireNonNull(em);}
  @Override protected DadosClienteJpa paraJpa(DadosCliente d){var j=DadosClienteJpa.de(Objects.requireNonNull(d)); d.getIdentificador().ifPresent(i->j.definirVersao(jpa.findById(Long.valueOf(i.toString())).orElseThrow().getVersao()));return j;}
  @Override protected DadosCliente paraAgregado(DadosClienteJpa j){return Objects.requireNonNull(j).paraDominio();}
  @Override protected Long paraIdentificadorJpa(DadosClienteIdentificador id){try{return Long.valueOf(Objects.requireNonNull(id).toString());}catch(NumberFormatException e){throw new AgregadoInexistenteExcecao("Dados do cliente inexistentes");}}
  @Override public DadosCliente buscarPorCliente(String cliente){return jpa.findByCliente(Objects.requireNonNull(cliente)).map(this::paraAgregado).orElseThrow(()->new AgregadoInexistenteExcecao("Dados do cliente inexistentes"));}
}
