package br.com.cesbank.cesbank.dominio.favoritos.favorito.spi;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;

/**
 * Valida formato/documento e normaliza o destino; no Pix, confirma existência do vínculo e titular.
 * Não movimenta saldo. Chaves diferentes da mesma conta devolvem a mesma identidade canônica.
 * Inexistência lança DestinoFavoritoInexistenteExcecao; indisponibilidade é erro distinto.
 */
public interface IDestinoFavoritoConsulta {
  DestinoValidado validar(DestinoFavorito destino);

  /** Confirma que o destino, inclusive bancário, está válido para voltar a ser utilizado. */
  DestinoValidado revalidar(DestinoFavorito destino);
}
