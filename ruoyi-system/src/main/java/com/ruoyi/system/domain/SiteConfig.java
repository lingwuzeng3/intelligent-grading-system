package com.ruoyi.system.domain;

import java.util.Date;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.annotation.Excel;

/**
 * 站点配置表 site_config
 * 官网 / PC后台 / 移动端 的标题、Logo、版权、技术支持、联系方式等品牌信息统一由此表配置。
 *
 * @author ruoyi
 */
public class SiteConfig extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @Excel(name = "主键ID")
    private Long id;

    /** 站点名称 */
    @Excel(name = "站点名称")
    private String siteName;

    /** 站点简称 */
    @Excel(name = "站点简称")
    private String siteShortName;

    /** 站点Logo */
    @Excel(name = "站点Logo")
    private String logo;

    /** 站点图标 */
    @Excel(name = "站点图标")
    private String favicon;

    /** 登录页主标题 */
    @Excel(name = "登录页主标题")
    private String loginTitle;

    /** 登录页副标题 */
    @Excel(name = "登录页副标题")
    private String loginSubtitle;

    /** 登录页说明标题 */
    @Excel(name = "登录页说明标题")
    private String loginCaption;

    /** 登录页底部版权 */
    @Excel(name = "登录页底部版权")
    private String loginFooterCopyright;

    /** 登录页技术支持 */
    @Excel(name = "登录页技术支持")
    private String loginFooterSupport;

    /** 登录页联系电话 */
    @Excel(name = "登录页联系电话")
    private String loginFooterPhone;

    /** 公共页面主按钮文案 */
    @Excel(name = "公共页主按钮文案")
    private String publicActionText;

    /** 首页主标题 */
    @Excel(name = "首页主标题")
    private String publicHomeTitle;

    /** 首页简介 */
    @Excel(name = "首页简介")
    private String publicHeroDescription;

    /** 项目展示区标题 */
    @Excel(name = "项目展示区标题")
    private String publicProjectSectionTitle;

    /** 公共页脚版权 */
    @Excel(name = "公共页脚版权")
    private String publicFooterCopyright;

    /** ICP备案号 */
    @Excel(name = "ICP备案号")
    private String publicFooterRecordNo;

    /** 公安备案号 */
    @Excel(name = "公安备案号")
    private String publicFooterPoliceNo;

    /** 联系人 */
    @Excel(name = "联系人")
    private String contactPerson;

    /** 联系电话 */
    @Excel(name = "联系电话")
    private String contactPhone;

    /** 联系邮箱 */
    @Excel(name = "联系邮箱")
    private String contactEmail;

    /** 联系微信 */
    @Excel(name = "联系微信")
    private String contactWechat;

    /** 联系地址 */
    @Excel(name = "联系地址")
    private String contactAddress;

    /** 排序 */
    @Excel(name = "排序")
    private Integer sort;

    /** 状态（0正常 1停用） */
    @Excel(name = "状态", readConverterExp = "0=正常,1=停用")
    private String status;

    /** 是否默认（Y是 N否） */
    @Excel(name = "是否默认", readConverterExp = "Y=是,N=否")
    private String isDefault;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getSiteName()
    {
        return siteName;
    }

    public void setSiteName(String siteName)
    {
        this.siteName = siteName;
    }

    public String getSiteShortName()
    {
        return siteShortName;
    }

    public void setSiteShortName(String siteShortName)
    {
        this.siteShortName = siteShortName;
    }

    public String getLogo()
    {
        return logo;
    }

    public void setLogo(String logo)
    {
        this.logo = logo;
    }

    public String getFavicon()
    {
        return favicon;
    }

    public void setFavicon(String favicon)
    {
        this.favicon = favicon;
    }

    public String getLoginTitle()
    {
        return loginTitle;
    }

    public void setLoginTitle(String loginTitle)
    {
        this.loginTitle = loginTitle;
    }

    public String getLoginSubtitle()
    {
        return loginSubtitle;
    }

    public void setLoginSubtitle(String loginSubtitle)
    {
        this.loginSubtitle = loginSubtitle;
    }

    public String getLoginCaption()
    {
        return loginCaption;
    }

    public void setLoginCaption(String loginCaption)
    {
        this.loginCaption = loginCaption;
    }

    public String getLoginFooterCopyright()
    {
        return loginFooterCopyright;
    }

    public void setLoginFooterCopyright(String loginFooterCopyright)
    {
        this.loginFooterCopyright = loginFooterCopyright;
    }

    public String getLoginFooterSupport()
    {
        return loginFooterSupport;
    }

    public void setLoginFooterSupport(String loginFooterSupport)
    {
        this.loginFooterSupport = loginFooterSupport;
    }

    public String getLoginFooterPhone()
    {
        return loginFooterPhone;
    }

    public void setLoginFooterPhone(String loginFooterPhone)
    {
        this.loginFooterPhone = loginFooterPhone;
    }

    public String getPublicActionText()
    {
        return publicActionText;
    }

    public void setPublicActionText(String publicActionText)
    {
        this.publicActionText = publicActionText;
    }

    public String getPublicHomeTitle()
    {
        return publicHomeTitle;
    }

    public void setPublicHomeTitle(String publicHomeTitle)
    {
        this.publicHomeTitle = publicHomeTitle;
    }

    public String getPublicHeroDescription()
    {
        return publicHeroDescription;
    }

    public void setPublicHeroDescription(String publicHeroDescription)
    {
        this.publicHeroDescription = publicHeroDescription;
    }

    public String getPublicProjectSectionTitle()
    {
        return publicProjectSectionTitle;
    }

    public void setPublicProjectSectionTitle(String publicProjectSectionTitle)
    {
        this.publicProjectSectionTitle = publicProjectSectionTitle;
    }

    public String getPublicFooterCopyright()
    {
        return publicFooterCopyright;
    }

    public void setPublicFooterCopyright(String publicFooterCopyright)
    {
        this.publicFooterCopyright = publicFooterCopyright;
    }

    public String getPublicFooterRecordNo()
    {
        return publicFooterRecordNo;
    }

    public void setPublicFooterRecordNo(String publicFooterRecordNo)
    {
        this.publicFooterRecordNo = publicFooterRecordNo;
    }

    public String getPublicFooterPoliceNo()
    {
        return publicFooterPoliceNo;
    }

    public void setPublicFooterPoliceNo(String publicFooterPoliceNo)
    {
        this.publicFooterPoliceNo = publicFooterPoliceNo;
    }

    public String getContactPerson()
    {
        return contactPerson;
    }

    public void setContactPerson(String contactPerson)
    {
        this.contactPerson = contactPerson;
    }

    public String getContactPhone()
    {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone)
    {
        this.contactPhone = contactPhone;
    }

    public String getContactEmail()
    {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail)
    {
        this.contactEmail = contactEmail;
    }

    public String getContactWechat()
    {
        return contactWechat;
    }

    public void setContactWechat(String contactWechat)
    {
        this.contactWechat = contactWechat;
    }

    public String getContactAddress()
    {
        return contactAddress;
    }

    public void setContactAddress(String contactAddress)
    {
        this.contactAddress = contactAddress;
    }

    public Integer getSort()
    {
        return sort;
    }

    public void setSort(Integer sort)
    {
        this.sort = sort;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getIsDefault()
    {
        return isDefault;
    }

    public void setIsDefault(String isDefault)
    {
        this.isDefault = isDefault;
    }
}