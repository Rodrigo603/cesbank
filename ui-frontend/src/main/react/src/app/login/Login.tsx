import { useMutation } from '@tanstack/react-query';
import { Button, Form } from 'react-bootstrap';
import { useForm } from 'react-hook-form';
import { Link, useNavigate, useSearchParams } from 'react-router';
import { entrar, mensagemErroAutenticacao, useNotificacoes } from '../../d5';

interface Credenciais {
  usuario: string;
  senha: string;
}

/** Só aceita retorno para um caminho da própria aplicação, nunca para outro site. */
function destinoDeRetorno(retorno: string | null): string {
  return retorno?.startsWith('/') && !retorno.startsWith('//') ? retorno : '/';
}

export function Login() {
  const navegar = useNavigate();
  const [parametros] = useSearchParams();
  const { publicar } = useNotificacoes();
  const {
    register,
    handleSubmit,
    formState: { isValid },
  } = useForm<Credenciais>({ mode: 'onChange' });

  const { mutate, isPending } = useMutation({
    mutationFn: ({ usuario, senha }: Credenciais) => entrar(usuario, senha),
    // replace evita que /login fique no histórico do navegador — senão um "voltar" retornaria
    // para a tela de login.
    onSuccess: () => navegar(destinoDeRetorno(parametros.get('retorno')), { replace: true }),
    onError: (erro) => publicar('erro', mensagemErroAutenticacao(erro), 0),
  });

  return (
    <div className="cb-entrada">
      <section className="cb-entrada-cartao">
        <h1>Entrar</h1>
        <p className="cb-entrada-apoio">Acesse sua conta com seu usuário e senha.</p>
        <Form onSubmit={handleSubmit((credenciais) => mutate(credenciais))} noValidate>
          <Form.Group className="mb-3" controlId="usuario">
            <Form.Label>Usuário</Form.Label>
            <Form.Control
              autoFocus
              autoComplete="username"
              {...register('usuario', { required: true })}
            />
          </Form.Group>
          <Form.Group className="mb-4" controlId="senha">
            <Form.Label>Senha</Form.Label>
            <Form.Control
              type="password"
              autoComplete="current-password"
              {...register('senha', { required: true })}
            />
          </Form.Group>
          <Button type="submit" size="lg" className="w-100" disabled={!isValid || isPending}>
            {isPending ? 'Entrando…' : 'Entrar'}
          </Button>
        </Form>
        <p className="cb-entrada-rodape">
          Ainda não é cliente?{' '}
          <Link to="/cadastro/solicitacao-abertura-conta/inclusao">Abra sua conta</Link>
        </p>
      </section>
    </div>
  );
}
