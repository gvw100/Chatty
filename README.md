Hello world! I'm Gavin and this is my CS50 final project.

Note from future Gavin: I made this in grade 10 in a week, so ... hopefully that's impressive.  
Here's a [link to an old video demo](https://www.youtube.com/watch?v=j35a_zDd6dE).

For my final project, I created a messaging app on android called Chatty, using android studio and a NoSQL database called Firestore. To chat with other
people, users must create an account, making a username and coming up with a password. My app also includes some password requirements where the password
must be at least 6 characters long and must include at least 1 lowercase letter, 1 uppercase letter, 1 number, and 1 symbol to ensure that their password
is secure. To ensure security, passwords are not stored directly in the database. Instead, they are added to a random string called a salt and then hashed
using a password hashing algorithm. The hashed password and the salt gets stored in the database and everytime a user logs in, the password is appended
to the salt and hashed and if the hashes match, then the password was typed correctly. Once users create an account and login, they'll be redirected to
the home page where they can search for other users and view their profiles. Each user's profile consists of a profile picture, their username, the date
they joined, and their profile description. By default, they'll have a default profile picture and a description that reads "Hello World! This is
my Chatty Profile description" but they can easily customize by pressing the edit button in their profiles. If they wanted to chat with a particular user,
they would have to go to their profile and send a friend request, and if the request is accepted, they can chat via the direct messages page. If a user
were to navigate into a direct message, they will be met with a reverse recyclerview that is listening for real time changes in the database. Users can
edit or delete their own messages by pressing the delete and edit icons next to a message. Any new messages, edits, or deletes will be rendered in real
time because of the realtime listener that gets called every time the documents within the messages collection change in some way
(a new message, editing a message, deleting a message). In my app, not only can users chat through direct messages, but they may also create group chats
as well. To create a group chat, a user must navigate to the group chat page and tap on the plus button, which will trigger a popup where the user can
give the group chat a name, add friends, and invite other people who they aren't friends with. Friends are added to the group chat immediately but
non-friends will be sent a group invite that they can accept or decline in the group invites page. Finally I created a simple settings page in which users
have the ability to change their password.

This was Chatty!
