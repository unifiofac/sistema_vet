# Sistema Veterinário
## Integrantes: rafael rosa vieira, guilherme dos santos alves, joão pedro veiga manosso, álvaro henrique de moraes cruz, francisco javier gomez cervantes. ##


Sistema de gestão de clínica veterinária (Projeto Integrador).

- `vet-backend/`: API Spring Boot 4 (Java 21), JWT, PostgreSQL, chat de IA com Gemini
- `vet-frontend/`: Angular 22 com NgModules (`standalone: false`), roteamento, SSR desligado e Angular Material
- `vet-backend/postman/`: coleção Postman

## Acesso para teste

- Site: https://vetsoft-clinica.netlify.app
- API: https://vet-backend-ogo1.onrender.com/api/health

| Perfil | E-mail | Senha | Caso nao funcione alguma senha entrar em contato com o email do admin.
|---|---|---|
| Admin | `rafaelrosavieira4@gmail.com` | `Rafa26032304` |
| Veterinário | `guilhermevet@gmail.com` | `gui123` |
| Recepcionista | `javiercubano@gmail.com` | `cubano123` |
| Cliente | `alvarocruz@gmail.com` | `alvaro123` |
| Cliente | `jotape@gmail.com` | `jotape123` |


A hospedagem gratuita "dorme" após 15 minutos parada: a primeira abertura pode levar cerca de 1 minuto.
Não há cadastro público: os usuários são criados por dentro do sistema, em Veterinários, Recepcionistas e Clientes.

## Perfis

- **Veterinário:** tudo. Registra atendimento (diagnóstico e prescrição), exclui registros, cadastra veterinários, recepcionistas e folgas, vê a auditoria e usa a IA.
- **Recepcionista:** cadastra e edita clientes, pacientes e agendamentos. Não exclui, não registra atendimento e não usa a IA.
- **Cliente:** vê os próprios pets e consultas e cancela as que ainda vão acontecer.

## Funcionalidades

- **Recepção** (`/app/recepcao`): busca o cliente, mostra os dados dele e dos pacientes, lista os veterinários com horários livres e confirma o agendamento.
- **Agenda:** segunda a sábado, 08:00 às 18:00, de 30 em 30 minutos, com expediente e folgas por veterinário. O servidor impede dois pacientes com o mesmo veterinário no mesmo horário, dois horários iguais para o mesmo paciente e datas passadas.
- **Atendimentos:** prontuário com diagnóstico, prescrição e observações.
- **Dashboard:** 4 indicadores, pacientes por espécie e próximos agendamentos.
- **CRUD completo** de clientes, pacientes, veterinários, recepcionistas, agendamentos e folgas, com busca e paginação.
- **Segurança:** senhas com BCrypt, troca de senha, validação de CPF e telefone, auditoria de criações, alterações e exclusões, limite de requisições por IP.

Fluxo de teste: cadastrar cliente, cadastrar paciente, agendar na Recepção, registrar o atendimento como veterinário e conferir no painel do cliente.

## Rodar localmente

```bash
cd vet-backend
export GEMINI_API_KEY=sua-chave GEMINI_MODEL=nome-do-modelo
export JWT_SECRET=texto-aleatorio-com-mais-de-32-caracteres
export ADMIN_EMAIL=voce@email.com ADMIN_SENHA=senha-forte-8-ou-mais
./mvnw spring-boot:run

cd ../vet-frontend
npm install && npm start   # http://localhost:4200
```

Sem `JDBC_DATABASE_URL`, o backend usa H2 em arquivo. `SEED_DEMO=true` com `SEED_SENHA` cria dados de exemplo.

## Variáveis do backend

| Variável | Para quê |
|---|---|
| `GEMINI_API_KEY`, `GEMINI_MODEL` | IA (`GEMINI_MODEL_RESERVA` é opcional) |
| `JWT_SECRET` | assinatura dos tokens, mínimo 32 caracteres |
| `CORS_ORIGINS` | URL do frontend, sem barra no final |
| `JDBC_DATABASE_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL |
| `ADMIN_EMAIL`, `ADMIN_SENHA`, `ADMIN_CRMV` | primeiro veterinário, com o banco vazio |

## Publicação

- **Banco e backend:** Render (PostgreSQL e serviço Docker, pasta `vet-backend`, health check `/api/health`).
- **Frontend:** Netlify, base `vet-frontend`, build `npm ci && npm run build`, publicação `dist/vet-frontend/browser`. A URL da API fica em `vet-frontend/src/environments/environment.ts`.

## Diagrama de classes

<img width="606" height="863" alt="image" src="https://github.com/user-attachments/assets/53bec0f5-ddcd-48c9-be53-a2c74ae1383e" />

Os usuários (Cliente, Veterinário e Recepcionista) têm também a senha, guardada como hash BCrypt. A Recepcionista opera o sistema e não se relaciona com as outras entidades. A Auditoria guarda só o tipo e o id do usuário, o método, o caminho e o resultado.
