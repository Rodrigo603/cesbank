import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { consultaFavoritos, favoritoApi, atualizarFavoritos, baseFavorito } from './favorito.api';
import estilos from './favorito.module.css';
export const loader = () => clienteConsultas.ensureQueryData(consultaFavoritos());
export function ListaFavoritos() {
  const [pagina, irPara] = useState(0);
  const { data } = useSuspenseQuery(consultaFavoritos(pagina));
  const [remover, confirmarRemocao] = useState<string>();
  const { publicar } = useNotificacoes();
  const acao = useMutation({
    mutationFn: async ({ id, tipo }: { id: string; tipo: 'remover' | 'revalidar' }) => {
      if (tipo === 'remover') {
        await favoritoApi.remover(id);
        return { mensagem: 'Favorito removido', invalido: false };
      }
      const r = await favoritoApi.revalidar(id);
      return {
        mensagem: r.invalido
          ? 'Destino inexistente. O favorito continua inválido.'
          : 'Destino validado',
        invalido: r.invalido,
      };
    },
    onSuccess: async (r) => {
      confirmarRemocao(undefined);
      await atualizarFavoritos();
      publicar(r.invalido ? 'erro' : 'sucesso', r.mensagem);
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Favoritos</h1>
      <p>Destinatários salvos para reutilizar em transferências.</p>
      <Link to={baseFavorito + '/inclusao'}>Novo favorito</Link>
      <section className={estilos['cartao']}>
        <h2>Meus favoritos ({data.resultado.total})</h2>
        {remover && (
          <section role="dialog" aria-label="Confirmar remoção">
            <p>Remover este favorito? O histórico das transferências será preservado.</p>
            <div className={estilos['acoes']}>
              <button
                disabled={acao.isPending}
                onClick={() => acao.mutate({ id: remover, tipo: 'remover' })}
              >
                Confirmar remoção
              </button>
              <button disabled={acao.isPending} onClick={() => confirmarRemocao(undefined)}>
                Voltar
              </button>
            </div>
          </section>
        )}
        {data.resultado.projecoes.length === 0 && <p>Nenhum favorito cadastrado nesta página.</p>}
        <ul className={estilos['lista']}>
          {data.resultado.projecoes.map((f) => (
            <li key={f.identificador}>
              <div>
                <strong>{f.apelido}</strong>
                {f.invalido && (
                  <span className={estilos['invalido']}>Inválido — requer revalidação</span>
                )}
                <p>
                  {f.tipo === 'PIX' ? f.chave : `Agência ${f.agencia} · Conta ${f.conta}`}
                  {f.nomeTitular && ` · ${f.nomeTitular}`}
                </p>
              </div>
              <div className={estilos['acoes']}>
                <button
                  disabled={acao.isPending}
                  onClick={() => acao.mutate({ id: f.identificador, tipo: 'revalidar' })}
                >
                  {f.invalido ? 'Revalidar destino' : 'Testar destino'}
                </button>
                <Link to={baseFavorito + '/' + f.identificador + '/alteracao'}>Editar</Link>
                <button disabled={acao.isPending} onClick={() => confirmarRemocao(f.identificador)}>
                  Remover
                </button>
              </div>
            </li>
          ))}
        </ul>
        <p>A edição ou remoção de um favorito não altera transferências já realizadas.</p>
        <nav className={estilos['acoes']} aria-label="Paginação">
          <button disabled={pagina === 0} onClick={() => irPara(pagina - 1)}>
            Anterior
          </button>
          <span>Página {pagina + 1}</span>
          <button
            disabled={(pagina + 1) * 20 >= data.resultado.total}
            onClick={() => irPara(pagina + 1)}
          >
            Próxima
          </button>
        </nav>
        {acao.isError && <p role="alert">{mensagemErro(acao.error)}</p>}
      </section>
    </main>
  );
}
