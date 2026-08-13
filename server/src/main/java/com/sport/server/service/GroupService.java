package com.sport.server.service;

import com.sport.common.model.Application;
import com.sport.common.model.ApplicationStatus;
import com.sport.common.model.SportGroup;
import com.sport.server.dao.ApplicationDao;
import com.sport.server.dao.SportGroupDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Сервис управления группами и заявками.
 */
public class GroupService {

    private static final Logger log = LoggerFactory.getLogger(GroupService.class);
    private final SportGroupDao groupDao = new SportGroupDao();
    private final ApplicationDao applicationDao = new ApplicationDao();

    public SportGroup createGroup(SportGroup g) throws ServiceException {
        if (g.getGroupName() == null || g.getGroupName().isBlank())
            throw new ServiceException("Название группы обязательно");
        if (g.getSportType() == null || g.getSportType().isBlank())
            throw new ServiceException("Вид спорта обязателен");
        if (g.getTrainerId() <= 0)
            throw new ServiceException("Тренер обязателен");
        if (g.getMaxMembers() <= 0)
            throw new ServiceException("Максимум участников должен быть > 0");
        if (!groupDao.save(g)) throw new ServiceException("Не удалось создать группу");
        return g;
    }

    public boolean updateGroup(SportGroup g) {
        return groupDao.save(g);
    }

    public boolean deleteGroup(int groupId) {
        return groupDao.delete(groupId);
    }

    public Application submitApplication(int userId, int groupId) throws ServiceException {
        if (applicationDao.existsActive(userId, groupId))
            throw new ServiceException("Вы уже состоите в этой группе или ваша заявка ожидает рассмотрения");
        Application a = new Application();
        a.setUserId(userId);
        a.setGroupId(groupId);
        a.setStatus(ApplicationStatus.PENDING);
        if (!applicationDao.save(a))
            throw new ServiceException("Не удалось подать заявку");
        return a;
    }

    public boolean approveApplication(int applicationId) throws ServiceException {
        Application a = applicationDao.findById(applicationId);
        if (a == null) throw new ServiceException("Заявка не найдена");
        SportGroup g = groupDao.findById(a.getGroupId());
        if (g == null) throw new ServiceException("Группа не найдена");
        if (g.getCurrentMembersCount() >= g.getMaxMembers())
            throw new ServiceException("В группе нет свободных мест (" +
                    g.getCurrentMembersCount() + "/" + g.getMaxMembers() + ")");
        if (!groupDao.addMember(g.getGroupId(), a.getUserId()))
            throw new ServiceException("Не удалось добавить спортсмена в группу");
        applicationDao.updateStatus(applicationId, ApplicationStatus.APPROVED);
        return true;
    }

    public boolean rejectApplication(int applicationId) {
        return applicationDao.updateStatus(applicationId, ApplicationStatus.REJECTED);
    }

    public static class ServiceException extends Exception {
        public ServiceException(String msg) { super(msg); }
    }
}
