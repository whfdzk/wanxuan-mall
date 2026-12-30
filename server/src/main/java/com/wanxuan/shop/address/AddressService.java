package com.wanxuan.shop.address;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressService {
    private final AddressMapper mapper;

    public List<Address> list(long userId) {
        return mapper.selectList(Wrappers.<Address>lambdaQuery().eq(Address::getUserId, userId)
                .orderByDesc(Address::getIsDefault, Address::getId));
    }

    @Transactional
    public long save(long userId, Address a) {
        if (a.getId() != null) mine(userId, a.getId());
        else if (list(userId).size() >= 20) throw new BizException("最多保存 20 个地址");
        a.setUserId(userId);
        // 默认地址只能有一个；第一个地址自动当默认
        if (list(userId).isEmpty()) a.setIsDefault(true);
        if (Boolean.TRUE.equals(a.getIsDefault())) {
            mapper.update(Wrappers.<Address>lambdaUpdate().eq(Address::getUserId, userId).set(Address::getIsDefault, false));
        }
        mapper.insertOrUpdate(a);
        return a.getId();
    }

    public void remove(long userId, long id) {
        mine(userId, id);
        mapper.deleteById(id);
    }

    /** 拼成一行抄进订单 */
    public String receiver(long userId, long id) {
        Address a = mine(userId, id);
        return a.getName() + " " + a.getPhone() + " " + a.getDetail();
    }

    private Address mine(long userId, long id) {
        Address a = mapper.selectById(id);
        if (a == null || a.getUserId() != userId) throw new BizException("请选一个收货地址");
        return a;
    }
}
