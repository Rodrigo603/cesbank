import { useState } from 'react';
import { useMutation, useQuery, useSuspenseQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  consultaFavoritos,
  consultaInclusao,
  favoritoApi,
  atualizarFavoritos,
  baseFavorito,
} from './favorito.api';
import { FormularioFavorito } from './FormularioFavorito';
import estilos from './favorito.module.css';

export const loader = () =>
  Promise.all([
    clienteConsultas.ensureQueryData(consultaFavoritos()),
    clienteConsultas.ensureQueryData(consultaInclusao),
  ]);
export function ListaFavoritos() {
  const [pagina, irPara] = useState(0);
  const { data } = useSuspenseQuery(consultaFavoritos(pagina));
  const referencias = useQuery(consultaInclusao);
  const [versaoCadastro, reiniciarCadastro] = useState(0);
  const [remover, confirmarRemocao] = useState<string>();
  const { publicar } = useNotificacoes();
  const cadastro = useMutation({
    mutationFn: favoritoApi.cadastrar,
    onSuccess: async () => {
      await atualizarFavoritos();
      reiniciarCadastro((v) => v + 1);
      publicar('sucesso', 'Favorito cadastrado');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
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
      <div className={estilos['grade']}>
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
                  {!f.invalido && (
                    <Link to={baseFavorito + '/' + f.identificador + '/transferencia'}>
                      Transferir
                    </Link>
                  )}
                  <button
                    disabled={acao.isPending}
                    onClick={() => acao.mutate({ id: f.identificador, tipo: 'revalidar' })}
                  >
                    {f.invalido ? 'Revalidar destino' : 'Testar destino'}
                  </button>
                  <Link to={baseFavorito + '/' + f.identificador + '/alteracao'}>Editar</Link>
                  <button
                    disabled={acao.isPending}
                    onClick={() => confirmarRemocao(f.identificador)}
                  >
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
        <section className={estilos['cadastro']} aria-labelledby="titulo-novo-favorito">
          <h2 id="titulo-novo-favorito">Novo favorito</h2>
          {referencias.data && (
            <FormularioFavorito
              key={versaoCadastro}
              referencias={referencias.data}
              ocupado={cadastro.isPending}
              enviar={(pedido) => cadastro.mutate(pedido)}
            />
          )}
          {referencias.isPending && <p>Carregando formulário…</p>}
          {referencias.isError && <p role="alert">{mensagemErro(referencias.error)}</p>}
          {cadastro.isError && <p role="alert">{mensagemErro(cadastro.error)}</p>}
        </section>
      </div>
    </main>
  );
}
