package com.example.platform.core.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisXMLLanguageDriver;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.type.JdbcType;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.annotation.MapperScan;
import org.mybatis.spring.transaction.SpringManagedTransactionFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import javax.sql.DataSource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 主数据源配置类
 * @author ffcs
 *
 */
@Slf4j
@Configuration
@ConditionalOnProperty("spring.datasource.clickhouse.jdbc-url")
@MapperScan(basePackages = "com.example.platform.modules.clickhouse.**.chmapper", sqlSessionTemplateRef  = "clickhouseSqlSessionTemplate")
public class ClickHouseDataSourceConfig {
    ClickHouseDataSourceConfig(){
		log.info("~~~~~~~~~~~~~config: ClickhouseDataSourceConfiguration");
	}

    @Bean(name = "clickhouseDataSource")
    @ConfigurationProperties(prefix="spring.datasource.clickhouse")
    public DataSource dataSource() {
    	return DataSourceBuilder.create().build();
    }

    @Bean(name = "clickhouseSqlSessionFactory")
    public SqlSessionFactory sqlSessionFactory(@Qualifier("clickhouseDataSource") DataSource dataSource) throws Exception {

            MybatisSqlSessionFactoryBean factoryBean = new MybatisSqlSessionFactoryBean();
            // Mybatis-plus 分页查询设置
            Interceptor[] plugins = new Interceptor[1];
            plugins[0] = mybatisPlusInterceptor2();
            factoryBean.setPlugins(plugins);
            factoryBean.setDataSource(dataSource);
            MybatisConfiguration configuration = new MybatisConfiguration();
            configuration.setDefaultScriptingLanguage(MybatisXMLLanguageDriver.class);
            configuration.setJdbcTypeForNull(JdbcType.NULL);
            //GlobalConfigUtils.getGlobalConfig(configuration).setMetaObjectHandler(metaObjectHandler2());
            factoryBean.setConfiguration(configuration);
            factoryBean.setTransactionFactory(new SpringManagedTransactionFactory());
            // 设置Mapper.xml路径
            factoryBean.setMapperLocations(resolveMapperLocations(new String[]{"classpath*:chmappers/**/*Mapper.xml"}));
            return factoryBean.getObject();

    }

    /**
     * 读取classpath下的文件
     * @param mapperLocations
     * @return
     */
    public Resource[] resolveMapperLocations(String[] mapperLocations){
        ResourcePatternResolver resourceResolver = new PathMatchingResourcePatternResolver();
        List<Resource> resources = new ArrayList<Resource>();
        if (mapperLocations != null){
            for (String mapperLocation : mapperLocations){
                try                {
                    Resource[] mappers = resourceResolver.getResources(mapperLocation);
                    resources.addAll(Arrays.asList(mappers));
                }catch (IOException e){
                    // ignore
                }
            }
        }
        return resources.toArray(new Resource[resources.size()]);
    }
    /**
     * 分页插件 3.5.X
     * @author zhengkai.blog.csdn.net
     */
    @Bean
    public PaginationInnerInterceptor paginationInnerInterceptor2() {
        PaginationInnerInterceptor paginationInterceptor = new PaginationInnerInterceptor();
        // 设置最大单页限制数量，默认 500 条，-1 不受限制
        paginationInterceptor.setMaxLimit(-1L);
        paginationInterceptor.setDbType(DbType.MYSQL);
        // 开启 count 的 join 优化,只针对部分 left join
        paginationInterceptor.setOptimizeJoin(true);
        return paginationInterceptor;
    }

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor2(){
        MybatisPlusInterceptor mybatisPlusInterceptor = new MybatisPlusInterceptor();
        //mybatisPlusInterceptor.addInnerInterceptor(roledataScopeInterceptor());
        mybatisPlusInterceptor.addInnerInterceptor(paginationInnerInterceptor2());
        //mybatisPlusInterceptor.setInterceptors(Collections.singletonList(paginationInnerInterceptor2()));
        return mybatisPlusInterceptor;
    }

    @Bean(name = "clickhouseTransactionManager")
    public DataSourceTransactionManager transactionManager(@Qualifier("clickhouseDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean(name = "clickhouseSqlSessionTemplate")
    public SqlSessionTemplate sqlSessionTemplate(@Qualifier("clickhouseSqlSessionFactory") SqlSessionFactory sqlSessionFactory) throws Exception {
        return new SqlSessionTemplate(sqlSessionFactory);
    }
    
    @Bean(name = "clickhouseJdbcTemplate")
    public JdbcTemplate masterJdbcTemplate(
            @Qualifier("clickhouseDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

//    @Bean
//    public MetaObjectHandler metaObjectHandler2(){
//        return new MyMetaObjectHandler();
//    }

}
