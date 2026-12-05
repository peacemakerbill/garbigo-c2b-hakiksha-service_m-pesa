package com.garbigo.c2b_hakikisha.settings;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface RuntimeSettingRepository extends MongoRepository<RuntimeSetting, String> {
}
