[comment]: # (You may find the following markdown cheat sheet useful: https://www.markdownguide.org/cheat-sheet/. You may also consider using an online Markdown editor such as StackEdit or makeareadme.) 

## Project title: An Online Tool to Manage Pension Benefits

### Student name: Harshwardhan Sonawane

### Student email: *hss35@student.le.ac.uk*

### Project description: 
This project is about creating a secure and user-friendly Online Tool to Manage Pension Benefits where users can sign up, log in, and manage their own pension information. When registering, users will enter key details such as retirement age and pension scheme. The system will use this information to display summaries of their contributions, pension fund details, and estimated retirement benefits. Users can simulate various retirement scenarios by adjusting parameters such as retirement age, salary growth, and voluntary contributions.

The application will also include an admin panel to manage pension parameters, view user activity, and modify simulation rules. One of the core challenges is balancing simplicity with accurate pension projections, while ensuring secure access through JWT-based authentication.

The application will be developed using Java and Spring Boot for the backend and HTML, CSS, and JavaScript for the frontend. 

### List of requirements (objectives): 

[comment]: # (You can add as many additional bullet points as necessary by adding an additional hyphon symbol '-' at the end of each list) 

Essential:
- Users can register and log in with validation; secure session management using JWT
- Role-based access: users and admins have different access rights
- Profile page where users can view and update personal details (e.g., name, age, retirement date, pension scheme)
- Users can simulate estimated pension based on variables like age, salary, contribution % using compound growth
- Users can compare side-by-side projections for different retirement plans
- Users can view pension growth year-by-year in tabular format
- Admins can view all user accounts and monitor system logs
- Admins can configure pension parameters (e.g., inflation rate, tax thresholds, contribution caps) 

Desirable:
- Users can view a statement of past contributions
- Dynamic and responsive frontend interface supporting desktop and mobile browsers
- Error handling with user-friendly messages for login failures, form errors, and session expiry
- Strong frontend and backend input validation

Optional:
- Option to download pension statements in PDF
- Email notifications for important account updates or pension reports
- Pension goal suggestions based on user data
- Token expiration and refresh logic to enhance session control 


## Information about this repository
This is the repository that you are going to use **individually** for developing your project. Please use the resources provided in the module to learn about **plagiarism** and how plagiarism awareness can foster your learning.

Regarding the use of this repository, once a feature (or part of it) is developed and **working** or parts of your system are integrated and **working**, define a commit and push it to the remote repository. You may find yourself making a commit after a productive hour of work (or even after 20 minutes!), for example. Choose commit message wisely and be concise.

Please choose the structure of the contents of this repository that suits the needs of your project but do indicate in this file where the main software artefacts are located.
