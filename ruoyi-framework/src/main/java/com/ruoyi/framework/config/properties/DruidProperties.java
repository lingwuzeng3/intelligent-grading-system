package com.ruoyi.framework.config.properties;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import com.alibaba.druid.pool.DruidDataSource;

/**
 * druid 配置属性
 * 
 * @author ruoyi
 */
@Configuration
public class DruidProperties
{
    @Value("${spring.datasource.druid.initialSize}")
    private int initialSize;

    @Value("${spring.datasource.druid.minIdle}")
    private int minIdle;

    @Value("${spring.datasource.druid.maxActive}")
    private int maxActive;

    @Value("${spring.datasource.druid.maxWait}")
    private int maxWait;

    @Value("${spring.datasource.druid.connectTimeout}")
    private int connectTimeout;

    @Value("${spring.datasource.druid.socketTimeout}")
    private int socketTimeout;

    @Value("${spring.datasource.druid.timeBetweenEvictionRunsMillis}")
    private int timeBetweenEvictionRunsMillis;

    @Value("${spring.datasource.druid.minEvictableIdleTimeMillis}")
    private int minEvictableIdleTimeMillis;

    @Value("${spring.datasource.druid.maxEvictableIdleTimeMillis}")
    private int maxEvictableIdleTimeMillis;

    @Value("${spring.datasource.druid.validationQuery}")
    private String validationQuery;

    @Value("${spring.datasource.druid.testWhileIdle}")
    private boolean testWhileIdle;

    @Value("${spring.datasource.druid.testOnBorrow}")
    private boolean testOnBorrow;

    @Value("${spring.datasource.druid.testOnReturn}")
    private boolean testOnReturn;

    @Value("${spring.datasource.druid.keepAlive:true}")
    private boolean keepAlive;

    @Value("${spring.datasource.druid.keepAliveBetweenTimeMillis:60000}")
    private int keepAliveBetweenTimeMillis;

    @Value("${spring.datasource.druid.connectionErrorRetryAttempts:3}")
    private int connectionErrorRetryAttempts;

    @Value("${spring.datasource.druid.timeBetweenConnectErrorMillis:3000}")
    private int timeBetweenConnectErrorMillis;

    @Value("${spring.datasource.druid.breakAfterAcquireFailure:false}")
    private boolean breakAfterAcquireFailure;

    @Value("${spring.datasource.druid.failFast:false}")
    private boolean failFast;

    public DruidDataSource dataSource(DruidDataSource datasource)
    {
        /** 配置初始化大小、最小、最大 */
        datasource.setInitialSize(initialSize);
        datasource.setMaxActive(maxActive);
        datasource.setMinIdle(minIdle);

        /** 配置获取连接等待超时的时间 */
        datasource.setMaxWait(maxWait);
        
        /** 配置驱动连接超时时间，检测数据库建立连接的超时时间，单位是毫秒 */
        datasource.setConnectTimeout(connectTimeout);
        
        /** 配置网络超时时间，等待数据库操作完成的网络超时时间，单位是毫秒 */
        datasource.setSocketTimeout(socketTimeout);

        /** 配置间隔多久才进行一次检测，检测需要关闭的空闲连接，单位是毫秒 */
        datasource.setTimeBetweenEvictionRunsMillis(timeBetweenEvictionRunsMillis);

        /** 配置一个连接在池中最小、最大生存的时间，单位是毫秒 */
        datasource.setMinEvictableIdleTimeMillis(minEvictableIdleTimeMillis);
        datasource.setMaxEvictableIdleTimeMillis(maxEvictableIdleTimeMillis);

        /**
         * 用来检测连接是否有效的sql，要求是一个查询语句，常用select 'x'。如果validationQuery为null，testOnBorrow、testOnReturn、testWhileIdle都不会起作用。
         */
        datasource.setValidationQuery(validationQuery);
        /** 建议配置为true，不影响性能，并且保证安全性。申请连接的时候检测，如果空闲时间大于timeBetweenEvictionRunsMillis，执行validationQuery检测连接是否有效。 */
        datasource.setTestWhileIdle(testWhileIdle);
        /** 申请连接时执行validationQuery检测连接是否有效，做了这个配置会降低性能。 */
        datasource.setTestOnBorrow(testOnBorrow);
        /** 归还连接时执行validationQuery检测连接是否有效，做了这个配置会降低性能。 */
        datasource.setTestOnReturn(testOnReturn);
        /**
         * 远程 MySQL 的空闲连接常被网络设备/服务端悄悄断开，只靠 testWhileIdle 每 60s 巡检一次，
         * 两次巡检之间借到已断开的连接，SQL 会一直等 socketTimeout（60s）才报错，
         * 前端同样 60s 超时 → 用户看到「系统接口请求超时」。keepAlive 让空闲连接定期发心跳并剔除失效连接。
         */
        datasource.setKeepAlive(keepAlive);
        datasource.setKeepAliveBetweenTimeMillis(keepAliveBetweenTimeMillis);
        /**
         * 远程数据库短暂不可达时不能让应用启动直接失败（否则公网表现为「后端丢失」）。
         * 关闭 failFast、不在获取失败后中断，并按固定间隔重试，
         * 数据库恢复后连接池自动补齐可用连接。
         */
        datasource.setConnectionErrorRetryAttempts(connectionErrorRetryAttempts);
        datasource.setTimeBetweenConnectErrorMillis(timeBetweenConnectErrorMillis);
        datasource.setBreakAfterAcquireFailure(breakAfterAcquireFailure);
        datasource.setFailFast(failFast);
        return datasource;
    }
}
