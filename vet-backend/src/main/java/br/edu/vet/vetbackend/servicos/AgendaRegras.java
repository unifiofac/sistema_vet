package br.edu.vet.vetbackend.servicos;

import br.edu.vet.vetbackend.entidades.Veterinario;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public final class AgendaRegras {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    public static final LocalTime ABERTURA = LocalTime.of(8, 0);
    public static final LocalTime FECHAMENTO = LocalTime.of(18, 0);
    public static final int DURACAO_MINUTOS = 30;

    private AgendaRegras() {
    }

    public static LocalDateTime agora() {
        return LocalDateTime.now(FUSO);
    }

    public static List<LocalTime> horariosDoDia() {
        return horariosDoDia(ABERTURA, FECHAMENTO);
    }

    public static List<LocalTime> horariosDoDia(LocalTime inicio, LocalTime fim) {
        List<LocalTime> horarios = new ArrayList<>();
        for (LocalTime h = inicio; h.isBefore(fim); h = h.plusMinutes(DURACAO_MINUTOS)) {
            horarios.add(h);
        }
        return horarios;
    }

    public static LocalTime inicioDe(Veterinario v) {
        return v.getInicioExpediente() == null ? ABERTURA : v.getInicioExpediente();
    }

    public static LocalTime fimDe(Veterinario v) {
        return v.getFimExpediente() == null ? FECHAMENTO : v.getFimExpediente();
    }

    public static List<LocalTime> horariosDoDia(Veterinario v) {
        return horariosDoDia(inicioDe(v), fimDe(v));
    }

    public static boolean diaDeAtendimento(DayOfWeek dia) {
        return dia != DayOfWeek.SUNDAY;
    }

    public static boolean horarioValido(LocalDateTime dataHora, Veterinario v) {
        if (!diaDeAtendimento(dataHora.getDayOfWeek())) return false;
        return horariosDoDia(v).contains(dataHora.toLocalTime());
    }

    public static boolean horarioValido(LocalDateTime dataHora) {
        if (!diaDeAtendimento(dataHora.getDayOfWeek())) return false;
        return horariosDoDia().contains(dataHora.toLocalTime());
    }
}
