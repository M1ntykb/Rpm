export default {
  // 路由国际化
  route: {
    dashboard: 'Dashboard',
    document: 'Document'
  },
  // 登录页面国际化
  login: {
    brandTitle: 'Research Project Management System',
    brandDesc: 'Data-driven governance for transparent and traceable research management.',
    brandEdition: 'Enterprise Edition',
    brandLine: 'Precise insight for high-quality research operations.',
    pageTitle: 'Sign In',
    pageDesc: 'Access the research project management workspace',
    tenant: 'Tenant',
    selectPlaceholder: 'Please select/enter a company name',
    username: 'Username',
    password: 'Password',
    newPassword: 'New Password',
    confirmPassword: 'Confirm Password',
    forgotPassword: 'Forgot Password?',
    resetPassword: 'Reset Password',
    resetPasswordSuccess: 'Password reset successful. Please sign in with your new password',
    cancel: 'Cancel',
    login: 'Login',
    logging: 'Logging...',
    code: 'Verification Code',
    rememberPassword: 'Remember me',
    switchRegisterPage: 'Sign up now',
    rule: {
      tenantId: {
        required: 'Please enter your tenant id'
      },
      username: {
        required: 'Please enter your account'
      },
      password: {
        required: 'Please enter your password'
      },
      newPassword: {
        required: 'Please enter your new password',
        length: 'New password length must be between {min} and {max}'
      },
      confirmPassword: {
        required: 'Please confirm your new password',
        equalToPassword: 'The two passwords do not match'
      },
      code: {
        required: 'Please enter a verification code'
      }
    },
    error: {
      captchaInvalid: 'Verification code is invalid or expired. Please try again',
      userNotExists: 'Account does not exist. Please check the username',
      userNotExistsForReset: 'Account not found. Unable to reset password',
      passwordNotMatch: 'The two passwords do not match',
      tenantInvalid: 'Current tenant is invalid (not found/disabled/expired). Please contact admin'
    },
    social: {
      wechat: 'Wechat Login',
      maxkey: 'MaxKey Login',
      topiam: 'TopIam Login',
      gitee: 'Gitee Login',
      github: 'Github Login'
    }
  },
  // 注册页面国际化
  register: {
    brandTitle: 'Research Project Management System',
    brandDesc: 'Unified access, standardized workflow, full traceability.',
    brandEdition: 'Enterprise Edition',
    brandLine: 'Create an account to collaborate on research project management.',
    pageTitle: 'Create Account',
    pageDesc: 'Sign up to access research project management features',
    registerDisabled: 'Registration is disabled for current tenant. Please contact your administrator.',
    systemPrompt: 'System Prompt',
    selectPlaceholder: 'Please select/enter a company name',
    username: 'Username',
    password: 'Password',
    confirmPassword: 'Confirm Password',
    register: 'Register',
    registering: 'Registering...',
    registerSuccess: 'Congratulations, your {username} account has been registered!',
    code: 'Verification Code',
    switchLoginPage: 'Log in with an existing account',
    rule: {
      tenantId: {
        required: 'Please enter your tenant id'
      },
      username: {
        required: 'Please enter your account',
        length: 'The length of the user account must be between {min} and {max}'
      },
      password: {
        required: 'Please enter your password',
        length: 'The user password must be between {min} and {max} in length',
        pattern: "Can't contain illegal characters: {strings}"
      },
      code: {
        required: 'Please enter a verification code'
      },
      confirmPassword: {
        required: 'Please enter your password again',
        equalToPassword: 'The password entered twice is inconsistent'
      }
    },
    error: {
      captchaInvalid: 'Verification code is invalid or expired. Please refresh and retry',
      userExists: 'This username already exists. Please use another one',
      tenantInvalid: 'Current tenant is invalid (not found/disabled/expired). Please contact admin'
    }
  },
  // 导航栏国际化
  navbar: {
    full: 'Full Screen',
    language: 'Language',
    dashboard: 'Dashboard',
    document: 'Document',
    message: 'Message',
    layoutSize: 'Layout Size',
    selectTenant: 'Select Tenant',
    layoutSetting: 'Layout Setting',
    personalCenter: 'Personal Center',
    logout: 'Logout'
  },
  // 首页国际化
  dashboard: {
    bannerTitle: 'Research Project Management System',
    bannerDesc:
      'Focus on project application, approval workflows, and in-progress management, offering a clear and lightweight operations workspace.',
    quickAccessHeader: 'Quick Access',
    recentItemsHeader: 'Recent Items',
    trendTitle: 'Trend (Initiated Projects / Budget Execution Amount)',
    last6Months: 'Last 6 Months',
    last12Months: 'Last 12 Months',
    last24Months: 'Last 24 Months',
    loading: 'Loading...',
    current: 'Current',
    recentLoadFailed: 'Failed to load recent items, please try again later.',
    quickEntries: {
      applyProject: { title: 'Project Application', desc: 'Create and submit draft/formal applications' },
      applyPlan: { title: 'Application Plans', desc: 'Publish, close, and disable plans' },
      applyRule: { title: 'Application Rules', desc: 'Maintain category-based validation' },
      orgUsers: { title: 'Organizations & Users', desc: 'Maintain departments and leaders' }
    },
    stats: {
      totalProjects: { label: 'Total Projects', tip: 'Includes drafts, applications, and in-progress' },
      pendingApproval: { label: 'Pending Approvals', tip: 'Formal applications waiting for approval' },
      inProgress: { label: 'In-Progress Projects', tip: 'Enter execution after approval' },
      newThisMonth: { label: 'New This Month', tip: 'Statistics scope can be extended by department' },
      budgetExecutionTotal: { label: 'Budget Execution Total', tip: 'Cumulative executed amount (yuan)' },
      achievementsTotal: { label: 'Total Achievements', tip: 'Papers, patents, software copyrights, etc.' },
      milestonesTotal: { label: 'Milestone Total', tip: 'Cumulative project milestone count' },
      overdueMilestones: { label: 'Overdue Milestones', tip: 'Planned dates passed but not completed' }
    },
    chart: {
      legendInitiated: 'Initiated Projects',
      legendBudgetExecution: 'Budget Execution',
      axisInitiated: 'Initiated Projects',
      axisBudgetExecution: 'Budget Execution'
    }
  },
  projectManage: {
    hero: {
      title: 'Project Portfolio',
      subtitle: 'Unified management of research project ledgers, progress, and archived status',
      refresh: 'Refresh data'
    },
    metrics: {
      inProgress: { title: 'In-Progress Projects', desc: 'Approved for application and currently in execution' },
      archived: { title: 'Closed & Archived', desc: 'Historical project records with traceability' },
      total: { title: 'Total Projects', desc: 'Statistics under current filter conditions' }
    },
    tableHeader: 'Project List',
    filters: {
      projectNo: { label: 'Project No.', placeholder: 'Keyword search' },
      projectName: { label: 'Project Name', placeholder: 'Keyword search' },
      projectCategory: { label: 'Category', placeholder: 'All' },
      approvePassTime: { label: 'Approval Date', rangeSeparator: 'to', startPlaceholder: 'Start', endPlaceholder: 'End' }
    },
    actions: { search: 'Search', reset: 'Reset' },
    tabs: { inProgress: 'In-Progress Projects (Approved)', archived: 'Closed & Archived Projects' },
    tableColumns: {
      projectNo: 'Project No.',
      projectName: 'Project Name',
      category: 'Category',
      leader: 'Leader',
      undertakingDept: 'Undertaking Dept',
      projectStatus: 'Project Status',
      approvePassTime: 'Approval Date',
      actions: 'Actions'
    },
    tableActions: { detail: 'Details', milestoneDetail: 'Milestone Progress', processTrace: 'Process Trace', projectFile: 'Project Materials' },
    drawer: {
      title: 'Project Details',
      actions: {
        milestoneDetail: 'Milestone Progress',
        processTrace: 'Process Trace',
        statusLog: 'Status Change Log',
        exportDetail: 'Export Details'
      },
      metrics: {
        milestones: { title: 'Milestones (Completed / Total)' },
        budgetExecution: { title: 'Budget Execution (Count / Amount)' },
        achievements: { title: 'Achievements' }
      },
      sections: {
        baseInfo: 'Basic Info',
        closureInfo: 'Closure Info',
        members: 'Main Project Members',
        latestMilestones: 'Latest Milestones (5)',
        latestBudgetExecutions: 'Latest Budget Executions (5)',
        latestAchievements: 'Latest Achievements (5)'
      },
      labels: {
        projectNo: 'Project No.',
        projectName: 'Project Name',
        projectCategory: 'Category',
        projectStatus: 'Project Status',
        leader: 'Leader',
        undertakingDept: 'Undertaking Department',
        planStartDate: 'Planned Start Date',
        planEndDate: 'Planned End Date',
        totalBudgetAmount: 'Total Budget (yuan)',
        approvePassTime: 'Approval Date',
        researchSummary: 'Research Summary',
        backgroundNecessity: 'Background & Necessity',
        researchFoundation: 'Research Foundation & Conditions',
        progressPlan: 'Progress Plan',
        expectedTarget: 'Expected Goals',
        technicalRoute: 'Technical Route',
        innovationPoints: 'Innovation Points',
        expectedBenefits: 'Expected Benefits & Applications',
        keywords: 'Keywords',
        remark: 'Remarks',
        closureSummary: 'Closure Notes',
        acceptanceResult: 'Acceptance Conclusion',
        acceptanceDate: 'Acceptance Date',
        archiveTime: 'Archive Time',
        archiveUserName: 'Archived By'
      },
      memberColumns: {
        name: 'Name',
        gender: 'Gender',
        age: 'Age',
        education: 'Education',
        major: 'Major',
        title: 'Title',
        position: 'Position',
        projectRole: 'Role in Project'
      },
      latestMilestones: {
        columns: { name: 'Name', status: 'Status', planDate: 'Planned Date', actualDate: 'Actual Date' }
      },
      latestBudgetExecutions: {
        columns: { occurDate: 'Occurrence Date', amount: 'Amount', voucherNo: 'Voucher No.', summary: 'Summary' }
      },
      latestAchievements: {
        columns: { title: 'Achievement Name', type: 'Type', publishDate: 'Publish Date', publishOrg: 'Publishing Organization' }
      }
    },
    statusLogDialog: {
      title: 'Project Status Change Log (Structured Trace)',
      actions: { exportExcel: 'Export Excel' },
      tableColumns: {
        operateTime: 'Operation Time',
        changeType: 'Change Type',
        fieldCode: 'Field',
        beforeValue: 'Before',
        afterValue: 'After',
        changeReason: 'Reason',
        operatorNickName: 'Operator'
      }
    }
  },
  projectApply: {
    labels: {
      projectName: 'Project Name',
      projectNo: 'Project No.',
      projectCategory: 'Project Category',
      applyStatus: 'Application Stage',
      projectStatus: 'Project Status',
      undertakingDept: 'Undertaking Department'
    },
    placeholders: {
      fuzzyQuery: 'Keyword search',
      projectNoFuzzy: 'Keyword search (generated after approval)',
      all: 'All',
      selectDept: 'Select Department'
    },
    actions: {
      search: 'Search',
      reset: 'Reset',
      export: 'Export',
      addDraft: 'Add Draft',
      edit: 'Edit',
      delete: 'Delete',
      submitPre: 'Pre-Submission',
      submitFormal: 'Formal Submission'
    },
    tableColumns: {
      projectNo: 'Project No.',
      projectName: 'Project Name',
      category: 'Category',
      applyStatus: 'Application Stage',
      projectStatus: 'Project Status',
      leader: 'Leader',
      applicantName: 'Applicant',
      undertakingDept: 'Undertaking Dept',
      totalBudget: 'Budget (yuan)',
      createTime: 'Created At',
      actions: 'Actions'
    },
    form: {
      projectName: { label: 'Project Name', placeholder: 'Project Name' },
      projectCategory: {
        label: 'Project Category',
        placeholder: 'Please select',
        otherOption: 'Other',
        otherHelp: 'When "Other" is selected, all published application plans are listed'
      },
      reportingUnit: { label: 'Reporting Unit', placeholder: 'e.g., Technology Innovation Center (may differ from Undertaking Dept.)' },
      applyFillDate: { label: 'Reporting Date', placeholder: 'Application form closing date' },
      applicantName: { label: 'Applicant', placeholder: 'Default current login user, can be edited' },
      applyAttachment: {
        label: 'Application Attachments',
        help: 'You can upload supporting materials, additional notes, etc. (stored independently from the project materials module)'
      },
      plan: {
        label: 'Application Plan',
        placeholder: 'Please select a published application plan (required before submitting pre/formal applications)'
      },
      undertakingDept: { label: 'Undertaking Department', placeholder: 'Select Undertaking Department' },
      leaderUserId: { label: 'Project Leader', placeholder: 'Select department first, then select leader' },
      planStartDate: { label: 'Planned Start Date', placeholder: 'Planned Start' },
      planEndDate: { label: 'Planned End Date', placeholder: 'Planned End' },
      totalBudgetAmount: {
        label: 'Total Project Funding (10k yuan)',
        help: 'Aggregated expenditure categories from the budget table below (excluding special grants)'
      },
      appliedBudgetAmount: {
        label: 'Requested Funding (10k yuan)',
        help: '= Total project funding (10k yuan) + total special grants (10k yuan), consistent with the cover "Requested Funding"'
      },
      keywords: { label: 'Keywords', placeholder: 'Technical keywords, business modules, etc. (comma-separated, optional)' },
      backgroundNecessity: {
        label: 'Main Purpose, Significance, and Necessity',
        placeholder: 'Project background & necessity, market demand, conversion prospects, and industrial impact, etc.'
      },
      researchFoundation: {
        label: 'Research Work Foundation and Conditions',
        placeholder: 'Existing technology and work foundation, available conditions, existing achievements, whether there is a carrier, etc.'
      },
      progressPlan: {
        label: 'Project Progress Plan',
        placeholder: 'Describe time nodes and main tasks by stage (can align with planned start/end dates)'
      },
      expectedTarget: { label: 'Research Objectives', placeholder: 'Overall goals, specific achievement forms, intellectual property, etc.' },
      researchSummary: {
        label: 'Main Research & Development Contents',
        placeholder: 'Specific R&D contents and key points; can be described in bullet points'
      },
      innovationPoints: {
        label: 'Innovation Points and Key Technical Problems to Solve',
        placeholder: 'Main technical characteristics, innovation points, key technical problems to solve'
      },
      technicalRoute: { label: 'Methods & Technical Route', placeholder: 'Research methods, process technical route, implementation plan, etc.' },
      expectedBenefits: {
        label: 'Expected Benefits & Applications',
        placeholder: 'Economic and social benefit analysis and achievement applications, industrialization alignment'
      },
      remark: { label: 'Other Notes', placeholder: 'Optional' },
      members: {
        divider: 'Main Project Members (typically <=5 people; hard projects 5~10 people)',
        addButton: 'Add Member',
        columns: {
          name: 'Name',
          gender: 'Gender',
          age: 'Age',
          education: 'Education',
          major: 'Major',
          title: 'Title',
          position: 'Position',
          projectRole: 'Role in Project',
          actions: 'Actions'
        },
        placeholders: {
          name: 'Name',
          gender: 'Gender',
          education: 'Undergrad/Master/PhD',
          major: 'Major',
          title: 'Title',
          position: 'Position',
          projectRole: 'e.g., Project Chief / Comprehensive Research'
        },
        gender: { male: 'Male', female: 'Female' }
      }
    },
    budget: {
      divider: 'Budget Table for Research Projects',
      descriptionHtml:
        'Partition by <strong>major categories</strong>: switches can disable entire category (amounts cleared); use <strong>multi-select</strong> to choose which budget lines to fill (including “Other” lines); leave empty to show all lines in the block. “Other” lines allow editing the expense item name.',
      exportButton: 'Export Budget Table (Excel)',
      switch: { activeText: 'Fill In This Category', inactiveText: 'Do Not Fill' },
      childSelect: { placeholder: 'Multi-select budget lines (empty = show all in this block)' },
      tableColumns: {
        index: 'No.',
        subject: 'Expense Item',
        amountWan: 'Amount (10k yuan)',
        remark: 'Budget Basis'
      },
      placeholders: { optional: 'Optional' },
      summary: {
        expenseTotalPrefix: 'Expense Total (10k yuan, excluding special grants): ',
        correspondsTo: '; corresponds to ',
        yuanSuffix: ' yuan',
        specialGrantTotalPrefix: 'Special Grant Total (10k yuan): ',
        appliedBudgetTotalPrefix: 'Requested Funding Total (10k yuan): '
      }
    },
    dialog: {
      confirm: 'Confirm',
      cancel: 'Cancel',
      titleDraft: 'Technology Research Project Application (Draft)',
      titleFormal: 'Technology Research Project Application'
    },
    validation: {
      budgetTotalRequired: 'Budget total is required',
      budgetTotalPositive: 'Budget total must be greater than 0',
      planEndAfterStart: 'The plan end date cannot be earlier than the plan start date',
      projectNameRequired: 'Project name cannot be empty',
      projectCategoryRequired: 'Project category cannot be empty',
      reportingUnitRequired: 'Please enter the approval unit / reporting unit',
      undertakingDeptRequired: 'Undertaking department cannot be empty',
      leaderRequired: 'Responsible person cannot be empty',
      planStartDateRequired: 'Plan start date cannot be empty',
      planEndDateRequired: 'Plan end date cannot be empty',
      backgroundNecessityRequired: 'Please enter the main purpose, significance, and necessity',
      researchFoundationRequired: 'Please enter the research work foundation and conditions',
      progressPlanRequired: 'Please enter the project progress plan',
      expectedTargetRequired: 'Please enter the research objectives',
      researchSummaryRequired: 'Please enter the main research & development contents',
      innovationPointsRequired: 'Please enter the innovation points and key technical problems to solve',
      technicalRouteRequired: 'Please enter the research methods and technical route',
      expectedBenefitsRequired: 'Please enter the expected benefits and applications'
    },
    modal: {
      exportBudgetWarning: 'Please save the project before exporting the budget table',
      success: {
        modify: 'Update successful',
        add: 'Add successful',
        delete: 'Delete successful',
        submitPre: 'Pre-submission submitted successfully',
        submitFormal: 'Formal submission submitted successfully'
      },
      confirm: {
        deleteSelected: 'Are you sure you want to delete the selected projects?',
        submitPre: 'Confirm to submit "{projectName}" from draft to pre-submission?',
        submitFormal: 'Confirm to submit "{projectName}" for formal submission? After submission, it will enter the project approval phase.'
      }
    }
  }
};
