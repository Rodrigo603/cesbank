import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link, useNavigate } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { consultaInclusao, favoritoApi, atualizarFavoritos, baseFavorito } from './favorito.api';
import { FormularioFavorito } from './FormularioFavorito';
import estilos from './favorito.module.css';

export const loader = () => clienteConsultas.ensureQueryData(consultaInclusao);

export function NovoFavorito() {
  const { data } = useSuspenseQuery(consultaInclusao);
  const { publicar } = useNotificacoes();
  const navegar = useNavigate();
  const acao = useMutation({
    mutationFn: favoritoApi.cadastrar,
    onSuccess: async () => {
      await atualizarFavoritos();
      publicar('sucesso', 'Favorito cadastrado');
      await navegar(baseFavorito + '/pesquisa');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Novo favorito</h1>
      <Link to={baseFavorito + '/pesquisa'}>Meus favoritos</Link>
      <FormularioFavorito
        referencias={data}
        ocupado={acao.isPending}
        enviar={(p) => acao.mutate(p)}
      />
      {acao.isError && <p role="alert">{mensagemErro(acao.error)}</p>}
    </main>
  );
}
