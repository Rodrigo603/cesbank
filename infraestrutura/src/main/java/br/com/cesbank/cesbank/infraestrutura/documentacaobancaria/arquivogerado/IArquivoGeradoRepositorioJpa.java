package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.arquivogerado;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IArquivoGeradoRepositorioJpa extends JpaRepository<ArquivoGeradoJpa, Long> {}
